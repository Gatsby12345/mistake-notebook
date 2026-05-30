package com.mistakenote.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mistakenote.common.JsonUtils;
import com.mistakenote.entity.converter.QuestionConverter;
import com.mistakenote.entity.domain.WeakPointAnalysisDO;
import com.mistakenote.entity.dto.ErrorTypeCountDTO;
import com.mistakenote.entity.model.WeakPointModel;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.vo.StatisticsVO;
import com.mistakenote.entity.vo.SubjectWeakPointsVO;
import com.mistakenote.entity.vo.WeakPointAnalysisVO;
import com.mistakenote.infrastructure.ai.AiServiceClient;
import com.mistakenote.infrastructure.algorithm.AlgorithmService;
import com.mistakenote.entity.domain.ErrorRecordDO;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.WeakPointAnalysisMapper;
import com.mistakenote.service.tx.WeakPointAnalysisTxService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 分析应用服务
 * <p>
 * 提供错题数据分析和统计功能
 *
 * @author mistake-note
 * @version 1.0.0
 * @see AlgorithmService
 */
@Slf4j
@Service
public class AnalysisAppService {

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    @Resource
    private WeakPointAnalysisMapper weakPointAnalysisMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private QuestionConverter converter;

    @Resource
    private AlgorithmService algorithmService;

    @Resource
    private AiServiceClient aiService;

    @Resource
    private WeakPointAnalysisTxService weakPointAnalysisTxService;

    /**
     * 薄弱点分析
     * <p>
     * 按学科分组统计薄弱点，并批量调用 AI 生成建议（只调用一次）
     *
     * @param subject 学科
     * @return 按学科分组的薄弱点列表
     */
    public List<SubjectWeakPointsVO> analyzeWeakPoints(String subject) {
        // 1. 获取错题（根据学科参数过滤）
        List<QuestionDO> entities = questionMapper.selectBySubject(subject);

        if (entities.isEmpty()) {
            return List.of();
        }

        // 2. 批量查询所有错误记录，避免 N+1 查询问题
        List<String> questionIds = entities.stream()
                .map(QuestionDO::getId)
                .toList();
        List<ErrorRecordDO> allErrors = errorRecordMapper.selectByQuestionIds(questionIds);

        // 3. 按题目ID分组错误记录
        Map<String, List<ErrorRecordDO>> errorsByQuestionId = allErrors.stream()
                .collect(Collectors.groupingBy(ErrorRecordDO::getQuestionId));

        // 4. 按学科分组题目并构建领域模型
        Map<String, List<QuestionModel>> questionsBySubject = new HashMap<>();
        for (QuestionDO entity : entities) {
            String entitySubject = entity.getSubject() != null ? entity.getSubject() : "其他";
            List<ErrorRecordDO> errors = errorsByQuestionId.getOrDefault(entity.getId(), List.of());
            QuestionModel questionModel = converter.toDomain(entity, errors.stream()
                    .map(converter::toDomain)
                    .toList());
            // 确保学科信息存在
            questionModel.setSubject(entitySubject);
            questionsBySubject.computeIfAbsent(entitySubject, k -> new ArrayList<>()).add(questionModel);
        }

        // 5. 按学科分析薄弱点，构建按学科分组的请求（缓存分析结果避免重复计算）
        List<SubjectWeakPointsVO> result = new ArrayList<>();
        Map<String, List<AiServiceClient.WeakPointSuggestionRequest>> weakPointsBySubject = new HashMap<>();
        Map<String, WeakPointAnalysisVO> weakPointMap = new HashMap<>();
        // 缓存每个学科的薄弱点分析结果，避免重复调用算法服务
        Map<String, List<WeakPointModel>> weakPointsCache = new HashMap<>();

        for (Map.Entry<String, List<QuestionModel>> entry : questionsBySubject.entrySet()) {
            String subj = entry.getKey();
            List<QuestionModel> subjectQuestionModels = entry.getValue();

            // 算法分析该学科的薄弱点（只计算一次，结果缓存复用）
            List<WeakPointModel> weakPointModels = algorithmService.analyzeWeakPoints(subjectQuestionModels);
            weakPointsCache.put(subj, weakPointModels);

            List<AiServiceClient.WeakPointSuggestionRequest> requests = new ArrayList<>();
            for (WeakPointModel wp : weakPointModels) {
                // 收集用于批量 AI 调用的信息
                requests.add(new AiServiceClient.WeakPointSuggestionRequest(
                        wp.getKnowledgePoint(),
                        wp.getErrorCount(),
                        subj
                ));

                // 预创建 VO 对象
                WeakPointAnalysisVO vo = new WeakPointAnalysisVO();
                vo.setKnowledgePoint(wp.getKnowledgePoint());
                vo.setErrorCount(wp.getErrorCount());
                vo.setRelatedQuestionIds(wp.getRelatedQuestionIds());
                weakPointMap.put(wp.getKnowledgePoint(), vo);
            }

            if (!requests.isEmpty()) {
                weakPointsBySubject.put(subj, requests);
            }
        }

        // 6. 批量调用 AI 生成建议（只调用一次！）
        if (!weakPointsBySubject.isEmpty()) {
            log.info("批量生成薄弱点学习建议，共 {} 个学科，{} 个薄弱点",
                    weakPointsBySubject.size(),
                    weakPointsBySubject.values().stream().mapToInt(List::size).sum());
            Map<String, String> suggestions = aiService.batchGenerateSuggestions(weakPointsBySubject);
            suggestions.forEach((knowledgePoint, suggestion) -> {
                WeakPointAnalysisVO vo = weakPointMap.get(knowledgePoint);
                if (vo != null) {
                    vo.setSuggestion(suggestion);
                }
            });
        }

        // 7. 按学科组装最终结果（使用缓存的分析结果，避免重复计算）
        for (Map.Entry<String, List<QuestionModel>> entry : questionsBySubject.entrySet()) {
            String subj = entry.getKey();

            // 从缓存获取该学科的薄弱点分析结果
            List<WeakPointModel> weakPointModels = weakPointsCache.get(subj);

            List<WeakPointAnalysisVO> subjectWeakPoints = new ArrayList<>();
            int totalErrorCount = 0;

            for (WeakPointModel wp : weakPointModels) {
                WeakPointAnalysisVO vo = weakPointMap.get(wp.getKnowledgePoint());
                if (vo != null) {
                    // 确保建议存在（如果 AI 调用失败）
                    if (vo.getSuggestion() == null || vo.getSuggestion().isEmpty()) {
                        vo.setSuggestion("建议多做相关练习");
                    }
                    subjectWeakPoints.add(vo);
                    totalErrorCount += wp.getErrorCount();
                }
            }

            // 只添加有薄弱点的学科
            if (!subjectWeakPoints.isEmpty()) {
                SubjectWeakPointsVO subjectVo = new SubjectWeakPointsVO();
                subjectVo.setSubject(subj);
                subjectVo.setWeakPoints(subjectWeakPoints);
                subjectVo.setWeakPointCount(subjectWeakPoints.size());
                subjectVo.setTotalErrorCount(totalErrorCount);
                result.add(subjectVo);
            }
        }

        // 按薄弱点数量降序排列
        result.sort((a, b) -> b.getWeakPointCount() - a.getWeakPointCount());

        // 8. 持久化分析结果到数据库（通过独立的事务服务确保事务生效）
        weakPointAnalysisTxService.saveWeakPointAnalysis(result);

        return result;
    }

    /**
     * 查询薄弱点分析结果（从数据库读取，快速响应）
     *
     * @param subject 学科名称，null 时查询所有学科
     * @return 薄弱点分析列表（扁平化），按错误次数降序
     */
    public List<WeakPointAnalysisVO> queryWeakPoints(String subject) {
        // 查询数据库中的分析结果
        List<WeakPointAnalysisDO> entities = weakPointAnalysisMapper.selectBySubject(subject);

        if (entities.isEmpty()) {
            return List.of();
        }

        List<WeakPointAnalysisVO> result = new ArrayList<>();

        for (WeakPointAnalysisDO entity : entities) {
            WeakPointAnalysisVO vo = new WeakPointAnalysisVO();
            vo.setKnowledgePoint(entity.getKnowledgePoint());
            vo.setErrorCount(entity.getErrorCount());
            vo.setSuggestion(entity.getSuggestion());

            // 解析相关题目ID列表
            List<String> questionIds = JsonUtils.parseList(
                    entity.getRelatedQuestionIds(), objectMapper);
            vo.setRelatedQuestionIds(questionIds);

            result.add(vo);
        }

        return result;
    }

    /**
     * 获取错误类型分布
     *
     * @return 错误类型统计
     */
    public Map<String, Integer> getErrorTypeDistribution() {
        List<ErrorTypeCountDTO> stats = errorRecordMapper.countByErrorType();

        return stats.stream()
                .filter(dto -> dto.getErrorType() != null && dto.getCount() != null)
                .collect(Collectors.toMap(
                        ErrorTypeCountDTO::getErrorType,
                        ErrorTypeCountDTO::getCount
                ));
    }

    /**
     * 获取统计数据
     *
     * @return 统计信息
     */
    public StatisticsVO getStatistics() {
        // 统计总错题数
        long totalQuestions = questionMapper.count();

        // 统计总错误次数
        long totalErrors = errorRecordMapper.count();

        // 统计待复习数
        long pendingReviews = errorRecordMapper.countPending();

        // 统计各学科分布
        List<QuestionDO> all = questionMapper.selectAll();
        Map<String, Long> subjectDistribution = all.stream()
                .collect(Collectors.groupingBy(
                        QuestionDO::getSubject,
                        Collectors.counting()
                ));

        return StatisticsVO.builder()
                .totalQuestions(totalQuestions)
                .totalErrors(totalErrors)
                .pendingReviews(pendingReviews)
                .subjectDistribution(subjectDistribution)
                .build();
    }
}
