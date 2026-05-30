package com.mistakenote.infrastructure.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mistakenote.entity.enums.ErrorTypeEnum;
import com.mistakenote.entity.model.QuestionTagModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 本地 AI 服务实现
 * <p>
 * 基于 Spring AI + 百度千帆 API 实现的 AI 功能
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "local", matchIfMissing = true)
public class LocalAiService implements AiServiceClient {

    @Resource
    private ChatClient chatClient;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 自动标注题目标签
     * <p>
     * 使用 AI 识别题目的学科、难度、知识点等标签
     *
     * @param questionText 题目文本
     * @return 标签模型，包含学科、难度、知识点等；失败时返回 null
     */
    @Override
    public QuestionTagModel autoTag(String questionText) {
        try {
            String systemPrompt = loadPrompt("prompts/tag-question-system.st");
            String response = chatClient.prompt().system(systemPrompt).user(questionText).call().chatResponse().getResult().getOutput().getText();
            // 解析 JSON 数组
            return objectMapper.readValue(response, new TypeReference<>() {
            });
        } catch (Exception e) {
            log.error("知识点标注失败", e);
            return null;
        }
    }

    /**
     * 分类错误类型
     * <p>
     * 根据题目、错误答案和用户备注，使用 AI 判断错误原因类型
     *
     * @param question    题目文本
     * @param wrongAnswer 错误答案
     * @param userNote    用户备注
     * @return 错误类型枚举；失败时返回 OTHER
     */
    @Override
    public ErrorTypeEnum classifyError(String question, String wrongAnswer, String userNote) {
        try {
            String template = loadPrompt("prompts/classify-error.st");
            PromptTemplate promptTemplate = new PromptTemplate(template);
            Prompt prompt = promptTemplate.create(Map.of(
                    "question", question,
                    "wrongAnswer", wrongAnswer != null ? wrongAnswer : "",
                    "userNote", userNote != null ? userNote : ""
            ));

            log.info("[AI Request] Prompt messages: {}", prompt.getInstructions());
            String response = chatClient.prompt(prompt).call().chatResponse().getResult().getOutput().getText();
            log.info("[AI Response] Raw response: {}", response);

            try {
                return ErrorTypeEnum.valueOf(response);
            } catch (IllegalArgumentException e) {
                return ErrorTypeEnum.OTHER;
            }

        } catch (Exception e) {
            log.error("错误原因分类失败", e);
            return ErrorTypeEnum.OTHER;
        }
    }

    /**
     * 生成变式题
     * <p>
     * 基于原题生成指定数量的相似变式题，同时生成答案
     *
     * @param questionText 原题文本
     * @param subject      学科（如 MATH, PHYSICS 等）
     * @param count        生成数量
     * @return 变式题列表（包含题目和答案）；失败时返回空列表
     */
    @Override
    public List<QuestionWithAnswer> generateVariations(String questionText, String subject, int count) {
        try {
            // 加载 system 和 user 模板
            String systemPrompt = loadPrompt("prompts/generate-variation-system.st");
            String userTemplate = loadPrompt("prompts/generate-variation-user.st");

            // 构建 user prompt（含参数）
            PromptTemplate userPromptTemplate = new PromptTemplate(userTemplate);
            Prompt userPrompt = userPromptTemplate.create(Map.of(
                    "question", questionText,
                    "subject", subject,
                    "count", count
            ));

            // 调用 AI：system 定义格式，user 提供具体内容
            String response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt.getContents())
                    .call()
                    .chatResponse()
                    .getResult()
                    .getOutput()
                    .getText();

            log.info("[AI Response] 变式题生成结果: {}", response);

            // 解析 JSON 响应
            List<Map<String, String>> result = objectMapper.readValue(response, new TypeReference<>() {
            });

            return result.stream()
                    .map(item -> new QuestionWithAnswer(
                            item.get("question"),
                            item.get("answer")
                    ))
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("变式题生成失败", e);
            return List.of();
        }
    }

    /**
     * 批量生成学习建议
     * <p>
     * 针对多个薄弱知识点一次性生成个性化学习建议，按学科分组处理，减少 AI 调用次数
     *
     * @param weakPointsBySubject 按学科分组的薄弱点，Key=学科，Value=该学科的薄弱点列表
     * @return 知识点 -> 建议的映射；失败时返回空 Map
     */
    @Override
    public Map<String, String> batchGenerateSuggestions(Map<String, List<WeakPointSuggestionRequest>> weakPointsBySubject) {
        if (weakPointsBySubject == null || weakPointsBySubject.isEmpty()) {
            return Map.of();
        }

        // 收集所有薄弱点用于失败时返回默认建议
        List<WeakPointSuggestionRequest> allWeakPoints = weakPointsBySubject.values().stream()
                .flatMap(List::stream)
                .toList();

        if (allWeakPoints.isEmpty()) {
            return Map.of();
        }

        try {
            // 构建 Prompt
            StringBuilder promptBuilder = new StringBuilder();

            for (Map.Entry<String, List<WeakPointSuggestionRequest>> entry : weakPointsBySubject.entrySet()) {
                String subject = entry.getKey();
                List<WeakPointSuggestionRequest> points = entry.getValue();

                promptBuilder.append("【").append(subject).append("】\n");
                for (WeakPointSuggestionRequest wp : points) {
                    promptBuilder.append("- ")
                            .append(wp.knowledgePoint());
                }
                promptBuilder.append("\n");
            }

            String promptText = promptBuilder.toString();
            log.info("[AI Request] 批量生成学习建议，共 {} 个薄弱点", allWeakPoints.size());
            String systemPrompt = loadPrompt("prompts/analysis-system.st");
            String userPrompt = loadPrompt("prompts/analysis-user.st");
            PromptTemplate promptTemplate = new PromptTemplate(userPrompt);
            Prompt prompt = promptTemplate.create(Map.of(
                    "weakPoints", promptText
            ));
            String response = chatClient.prompt()
                    .user(prompt.getContents())
                    .system(systemPrompt)
                    .call()
                    .chatResponse()
                    .getResult()
                    .getOutput()
                    .getText();

            log.info("[AI Response] 批量建议生成结果: {}", response);

            // 解析 JSON 响应
            Map<String, String> result = objectMapper.readValue(response, new TypeReference<>() {
            });
            return result != null ? result : Map.of();

        } catch (Exception e) {
            log.error("批量建议生成失败", e);
            // 失败时返回默认建议
            return allWeakPoints.stream()
                    .collect(Collectors.toMap(
                            WeakPointSuggestionRequest::knowledgePoint,
                            r -> "建议多做相关练习",
                            (a, b) -> a
                    ));
        }
    }

    /**
     * 比对两道题是否是同一道题
     * <p>
     * 使用 AI 判断两道题目是否实质相同（例如只是数字不同或表述略有差异）
     *
     * @param newQuestion      新题目
     * @param existingQuestion 已有题目
     * @return 比对结果，包含是否相同、置信度和原因；失败时返回保守结果（认为不同）
     */
    @Override
    public QuestionComparisonResult compareQuestions(String newQuestion, String existingQuestion) {
        try {
            String template = loadPrompt("prompts/compare-question-user.st");
            PromptTemplate promptTemplate = new PromptTemplate(template);
            Prompt prompt = promptTemplate.create(Map.of(
                    "newQuestion", newQuestion,
                    "existingQuestion", existingQuestion
            ));
            String systemPrompt = loadPrompt("prompts/compare-question-system.st");
            log.info("[AI Request] 比对两道题是否是同一道");
            String response = chatClient.prompt().user(prompt.getContents()).system(systemPrompt).call().chatResponse().getResult().getOutput().getText();
            log.info("[AI Response] 比对结果: {}", response);

            // 解析JSON响应
            JsonNode json = objectMapper.readTree(response);

            boolean isSameQuestion = json.has("isSameQuestion") && json.get("isSameQuestion").asBoolean();
            double confidence = json.has("confidence") ? json.get("confidence").asDouble() : 0.5;
            String reason = json.has("reason") ? json.get("reason").asText() : "";

            return new QuestionComparisonResult(isSameQuestion, confidence, reason);

        } catch (Exception e) {
            log.error("题目比对失败", e);
            // 失败时返回保守结果（认为不同题）
            return new QuestionComparisonResult(false, 0.0, "比对失败：" + e.getMessage());
        }
    }

    /**
     * 加载提示词模板
     *
     * @param path 模板文件路径（classpath 下）
     * @return 模板内容
     * @throws IOException 读取失败时抛出
     */
    private String loadPrompt(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        try (var inputStream = resource.getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
