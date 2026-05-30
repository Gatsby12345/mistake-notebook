package com.mistakenote.infrastructure.rag;

import com.google.gson.JsonObject;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.param.SearchSimilarParam;
import io.milvus.client.MilvusServiceClient;
import io.milvus.param.MetricType;
import io.milvus.param.collection.FlushParam;
import io.milvus.param.dml.DeleteParam;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.response.SearchResultsWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 本地 RAG 服务实现
 *
 * 基于 Spring AI + Milvus 实现的向量检索
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "local", matchIfMissing = true)
public class LocalRagService implements RagService {

    @Resource
    private EmbeddingModel embeddingModel;

    @Resource
    private MilvusServiceClient milvusClient;

    @Value("${spring.ai.vectorstore.milvus.collection-name:mistake_notebook}")
    private String collectionName;

    @Value("${spring.ai.vectorstore.milvus.metric-type:COSINE}")
    private String metricType;

    @Override
    public List<SimilarQuestion> searchSimilar(SearchSimilarParam param) {
        try {
            log.info("开始向量搜索，查询内容: {}, topK: {}, 阈值: {}",
                    param.getQuery().substring(0, Math.min(50, param.getQuery().length())),
                    param.getTopK(),
                    param.getSimilarityThreshold());

            // 生成查询向量
            float[] queryArray = embeddingModel.embed(param.getQuery());
            log.debug("查询向量生成完成，维度: {}", queryArray.length);

            List<Float> queryVector = floatArrayToList(queryArray);

            // 构建过滤表达式
            String expr = buildFilterExpression(param.getKnowledgePoints(), param.getSubject());
            log.debug("过滤表达式: {}", expr);

            // 构建搜索参数
            SearchParam.Builder searchParamBuilder = SearchParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withVectorFieldName("embedding")
                    .withTopK(param.getTopK())
                    .withMetricType(MetricType.valueOf(metricType))
                    .withVectors(List.of(queryVector))
                    .withOutFields(Arrays.asList("questionId", "subject", "knowledgePoints", "type", "difficulty", "content"));

            if (expr != null && expr.length() > 0) {
                searchParamBuilder.withExpr(expr);
            }

            SearchParam searchParam = searchParamBuilder.build();

            var searchResults = milvusClient.search(searchParam);
            if (searchResults.getStatus() != 0) {
                log.error("Milvus 搜索失败: {}", searchResults.getMessage());
                return List.of();
            }

            SearchResultsWrapper resultsWrapper = new SearchResultsWrapper(searchResults.getData().getResults());
            List<SimilarQuestion> result = parseSearchResults(resultsWrapper, param.getSimilarityThreshold());
            log.info("向量搜索完成，返回 {} 条符合条件的题目", result.size());
            return result;

        } catch (Exception e) {
            log.error("相似题检索失败", e);
            return List.of();
        }
    }

    @Override
    public void indexQuestion(QuestionModel questionModel) {
        try {
            // 组合向量化内容
            String content = buildIndexContent(questionModel);

            // 生成 embedding 并转换为 List<Float>
            float[] embeddingArray = embeddingModel.embed(content);
            List<Float> embedding = floatArrayToList(embeddingArray);

            // 构建 metadata JSON
            JsonObject metadata = new JsonObject();
            metadata.addProperty("source", questionModel.getSource() != null ? questionModel.getSource() : "");
            metadata.addProperty("createdAt", questionModel.getCreatedAt() != null ? questionModel.getCreatedAt().toString() : "");
            metadata.addProperty("updatedAt", questionModel.getUpdatedAt() != null ? questionModel.getUpdatedAt().toString() : "");

            // 构建插入数据 - 顺序必须与 schema 定义一致
            List<InsertParam.Field> fields = new ArrayList<>();

            // questionId - 主键
            fields.add(new InsertParam.Field("questionId", List.of(questionModel.getId())));

            // subject
            fields.add(new InsertParam.Field("subject", List.of(
                    questionModel.getSubject() != null ? questionModel.getSubject() : ""
            )));

            // knowledgePoints - Array 类型
            List<String> kps = questionModel.getKnowledgePoints();
            List<List<String>> kpArray = kps != null ? List.of(kps) : List.of(new ArrayList<>());
            fields.add(new InsertParam.Field("knowledgePoints", kpArray));

            // type
            String type = questionModel.getType() != null ? questionModel.getType().name() : "";
            fields.add(new InsertParam.Field("type", List.of(type)));

            // difficulty
            fields.add(new InsertParam.Field("difficulty", List.of(
                    questionModel.getDifficulty() != null ? questionModel.getDifficulty() : ""
            )));

            // date - timestamp as Int64
            long timestamp = questionModel.getCreatedAt() != null
                    ? questionModel.getCreatedAt().toEpochSecond(java.time.ZoneOffset.UTC)
                    : System.currentTimeMillis() / 1000;
            fields.add(new InsertParam.Field("date", List.of(timestamp)));

            // embedding - FloatVector
            fields.add(new InsertParam.Field("embedding", List.of(embedding)));

            // content
            fields.add(new InsertParam.Field("content", List.of(content)));

            // metadata - JSON
            fields.add(new InsertParam.Field("metadata", List.of(metadata)));

            // 执行插入
            InsertParam insertParam = InsertParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withFields(fields)
                    .build();

            var result = milvusClient.insert(insertParam);
            if (result.getStatus() != 0) {
                log.error("Milvus 插入失败: {}", result.getMessage());
                throw new RuntimeException("Milvus insert failed: " + result.getMessage());
            }

            log.info("题目已索引到 Milvus: {}", questionModel.getId());

            // Flush 数据使其持久化并在 Attu 中可见
            FlushParam flushParam = FlushParam.newBuilder()
                    .addCollectionName(collectionName)
                    .build();
            milvusClient.flush(flushParam);
            log.debug("Milvus collection '{}' 已 flush", collectionName);

        } catch (Exception e) {
            log.error("题目索引失败: {}", questionModel.getId(), e);
            throw new RuntimeException("Failed to index question: " + questionModel.getId(), e);
        }
    }

    @Override
    public void deleteIndex(String questionId) {
        try {
            // 验证ID格式，防止注入
            if (!isValidQuestionId(questionId)) {
                log.error("非法的题目ID格式: {}", questionId);
                throw new IllegalArgumentException("非法的题目ID格式");
            }
            String expr = String.format("questionId == '%s'", escapeMilvusExpr(questionId));
            DeleteParam deleteParam = DeleteParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withExpr(expr)
                    .build();

            var result = milvusClient.delete(deleteParam);
            if (result.getStatus() != 0) {
                log.error("Milvus 删除失败: {}", result.getMessage());
                throw new RuntimeException("Milvus delete failed: " + result.getMessage());
            }

            log.info("题目索引已删除: {}", questionId);

        } catch (Exception e) {
            log.error("删除题目索引失败: {}", questionId, e);
        }
    }

    /**
     * 将 float[] 高效转换为 List<Float>
     * <p>
     * 使用 IntStream 索引遍历，代码更简洁且易于并行化（如需要）
     *
     * @param array float 数组
     * @return Float 列表
     */
    private List<Float> floatArrayToList(float[] array) {
        return IntStream.range(0, array.length)
                .mapToObj(i -> array[i])
                .collect(Collectors.toList());
    }

    @Override
    public List<SimilarQuestion> searchByKnowledgePoint(String knowledgePoint, int topK) {
        try {
            // 验证知识点输入，防止注入
            if (knowledgePoint == null || knowledgePoint.trim().isEmpty() || knowledgePoint.length() > 100) {
                log.warn("非法的知识点输入: {}", knowledgePoint);
                return List.of();
            }
            // 构建查询表达式：knowledgePoints 数组包含指定知识点
            // Milvus Array 类型使用 json_contains 或 array_contains
            String expr = String.format("array_contains(knowledgePoints, '%s')", escapeMilvusExpr(knowledgePoint));

            // 使用 query 方法进行标量过滤查询
            io.milvus.param.dml.QueryParam queryParam = io.milvus.param.dml.QueryParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withExpr(expr)
                    .withOutFields(Arrays.asList("questionId", "subject", "knowledgePoints", "type", "difficulty", "content"))
                    .withLimit((long) topK)
                    .build();

            var queryResults = milvusClient.query(queryParam);
            if (queryResults.getStatus() != 0) {
                log.error("Milvus 查询失败: {}", queryResults.getMessage());
                return List.of();
            }

            io.milvus.response.QueryResultsWrapper resultsWrapper = new io.milvus.response.QueryResultsWrapper(queryResults.getData());
            return parseQueryResults(resultsWrapper);

        } catch (Exception e) {
            log.error("知识点检索失败", e);
            return List.of();
        }
    }

    /**
     * 转义 Milvus 表达式中的特殊字符
     * <p>
     * 防止 Milvus 表达式注入攻击，转义单引号等危险字符
     *
     * @param input 原始输入字符串
     * @return 转义后的字符串
     */
    private String escapeMilvusExpr(String input) {
        if (input == null) {
            return "";
        }
        // 限制输入长度，防止资源耗尽攻击
        String trimmed = input.length() > 200 ? input.substring(0, 200) : input;
        // 转义单引号和反斜杠
        return trimmed.replace("\\", "\\\\").replace("'", "\\'");
    }

    /**
     * 验证题目ID格式（UUID格式）
     * <p>
     * 防止恶意构造的ID导致的注入风险
     *
     * @param questionId 题目ID
     * @return 是否有效
     */
    private boolean isValidQuestionId(String questionId) {
        if (questionId == null || questionId.isEmpty()) {
            return false;
        }
        // UUID格式验证：8-4-4-4-12的十六进制格式
        return questionId.matches("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    }

    /**
     * 构建索引内容
     * <p>
     * 将错题的题目、解析、知识点组合成用于向量化的文本
     *
     * @param questionModel 错题对象
     * @return 组合后的索引文本
     */
    private String buildIndexContent(QuestionModel questionModel) {
        StringBuilder sb = new StringBuilder();

        if (questionModel.getQuestionText() != null) {
            sb.append("题目：").append(questionModel.getQuestionText()).append("\n");
        }

        if (questionModel.getAnalysis() != null) {
            sb.append("解析：").append(questionModel.getAnalysis()).append("\n");
        }

        if (questionModel.getKnowledgePoints() != null && !questionModel.getKnowledgePoints().isEmpty()) {
            sb.append("知识点：").append(String.join(", ", questionModel.getKnowledgePoints())).append("\n");
        }

        return sb.toString();
    }

    /**
     * 构建过滤表达式
     */
    private String buildFilterExpression(List<String> knowledgePoints, String subject) {
        StringBuilder expr = new StringBuilder();

        // 知识点过滤：array_contains_any 表示包含任意一个知识点
        if (knowledgePoints != null && !knowledgePoints.isEmpty()) {
            List<String> kpExprs = new ArrayList<>();
            for (String kp : knowledgePoints) {
                kpExprs.add(String.format("array_contains(knowledgePoints, '%s')", escapeMilvusExpr(kp)));
            }
            expr.append("(").append(String.join(" or ", kpExprs)).append(")");
        }

        // 学科过滤
        if (subject != null && !subject.isEmpty()) {
            if (expr.length() > 0) {
                expr.append(" and ");
            }
            expr.append(String.format("subject == '%s'", escapeMilvusExpr(subject)));
        }

        return expr.length() > 0 ? expr.toString() : null;
    }

    /**
     * 解析难度字符串为整数
     *
     * @param difficulty 难度字符串
     * @return 难度整数值，解析失败返回 0
     */
    private Integer parseDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(difficulty);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 解析搜索结果
     */
    private List<SimilarQuestion> parseSearchResults(io.milvus.response.SearchResultsWrapper results, double similarityThreshold) {
        List<SimilarQuestion> questions = new ArrayList<>();
        List<io.milvus.response.SearchResultsWrapper.IDScore> idScores = results.getIDScore(0);
        if (idScores == null || idScores.isEmpty()) {
            log.debug("Milvus返回结果为空，未找到相似题目");
            return questions;
        }
        int numResults = idScores.size();
        log.debug("Milvus返回 {} 条原始结果，相似度阈值: {}", numResults, similarityThreshold);

        for (int i = 0; i < numResults; i++) {
            try {
                float score = (float) idScores.get(i).getScore();
                // Milvus COSINE 返回的是相似度（范围[-1, 1]），不是距离
                // 越接近1表示越相似，直接使用原始值
                double similarity = score;

                log.debug("搜索结果[{}]: COSINE相似度={}, 阈值={}",
                        i, score, similarityThreshold);

                if (similarity < similarityThreshold) {
                    log.debug("搜索结果[{}] 相似度 {} 低于阈值 {}，被过滤", i, similarity, similarityThreshold);
                    continue;
                }

                String questionId = (String) results.getFieldData("questionId", 0).get(i);
                String content = (String) results.getFieldData("content", 0).get(i);
                String subject = (String) results.getFieldData("subject", 0).get(i);
                @SuppressWarnings("unchecked")
                List<String> kps = (List<String>) results.getFieldData("knowledgePoints", 0).get(i);
                String type = (String) results.getFieldData("type", 0).get(i);
                String difficultyStr = (String) results.getFieldData("difficulty", 0).get(i);

                questions.add(new SimilarQuestion(
                        questionId,
                        content,
                        subject,
                        kps,
                        type,
                        parseDifficulty(difficultyStr),
                        similarity
                ));
            } catch (Exception e) {
                log.warn("解析搜索结果第 {} 条失败", i, e);
            }
        }

        return questions;
    }

    /**
     * 解析查询结果（标量过滤）
     */
    private List<SimilarQuestion> parseQueryResults(io.milvus.response.QueryResultsWrapper results) {
        List<SimilarQuestion> questions = new ArrayList<>();
        List<io.milvus.response.QueryResultsWrapper.RowRecord> rows = results.getRowRecords();

        for (io.milvus.response.QueryResultsWrapper.RowRecord row : rows) {
            try {
                Map<String, Object> fields = row.getFieldValues();

                String questionId = (String) fields.get("questionId");
                String content = (String) fields.get("content");
                String subject = (String) fields.get("subject");
                @SuppressWarnings("unchecked")
                List<String> kps = (List<String>) fields.get("knowledgePoints");
                String type = (String) fields.get("type");
                String difficultyStr = (String) fields.get("difficulty");

                questions.add(new SimilarQuestion(
                        questionId,
                        content,
                        subject,
                        kps,
                        type,
                        parseDifficulty(difficultyStr),
                        null  // 标量查询无相似度分数
                ));
            } catch (Exception e) {
                log.warn("解析查询结果失败", e);
            }
        }

        return questions;
    }
}
