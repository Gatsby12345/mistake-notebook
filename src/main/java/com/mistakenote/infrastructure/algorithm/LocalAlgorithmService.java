package com.mistakenote.infrastructure.algorithm;

import com.mistakenote.common.constant.SystemConstants;
import com.mistakenote.entity.enums.ReviewPriorityEnum;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.model.WeakPointModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 本地算法服务实现
 *
 * 基于 Java 实现的核心算法
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "local", matchIfMissing = true)
public class LocalAlgorithmService implements AlgorithmService {

    @Resource
    private Environment environment;

    private int[] getIntervals() {
        String intervalsStr = environment.getProperty("mistake-notebook.algorithm.review-intervals",
                SystemConstants.DEFAULT_REVIEW_INTERVALS_STR);
        return Arrays.stream(intervalsStr.split(","))
                .mapToInt(Integer::parseInt)
                .toArray();
    }

    /**
     * 计算下次复习时间
     * <p>
     * 基于艾宾浩斯遗忘曲线，根据错误次数和复习次数计算下次复习时间
     * <p>
     * 算法：
     * 1. 根据复习次数获取基础间隔（1, 2, 4, 7, 15, 30 天）
     * 2. 错误越多，间隔越短（系数 = 1 / (1 + 错误次数 * 0.3)）
     * 3. 最终间隔 = 基础间隔 * 系数
     *
     * @param errorCount  错误次数
     * @param reviewCount 已复习次数
     * @return 下次复习时间
     */
    @Override
    public LocalDateTime calculateNextReview(int errorCount, int reviewCount) {
        int[] intervals = getIntervals();
        // 基础间隔
        int baseInterval = reviewCount < intervals.length
                ? intervals[reviewCount]
                : intervals[intervals.length - 1];

        // 错误越多，间隔越短
        double factor = 1.0 / (1 + errorCount * 0.3);
        int adjustedInterval = (int) (baseInterval * factor);

        return LocalDateTime.now().plusDays(adjustedInterval);
    }

    /**
     * 计算复习优先级
     * <p>
     * 根据错误次数和复习次数计算优先级分数：
     * 分数 = 错误次数 * 10 - 复习次数 * 5
     * <p>
     * 分数 >= 20：高优先级
     * 分数 >= 10：中优先级
     * 分数 < 10：低优先级
     *
     * @param questionModel 错题对象
     * @return 优先级枚举
     */
    @Override
    public ReviewPriorityEnum calculatePriority(QuestionModel questionModel) {
        int errorCount = questionModel.getErrorCount();
        int reviewCount = questionModel.getReviewCount();

        // 计算优先级分数
        int score = errorCount * SystemConstants.PRIORITY_ERROR_COUNT_WEIGHT
                - reviewCount * SystemConstants.PRIORITY_REVIEW_COUNT_WEIGHT;

        if (score >= SystemConstants.HIGH_PRIORITY_THRESHOLD) {
            return ReviewPriorityEnum.HIGH;
        } else if (score >= SystemConstants.MEDIUM_PRIORITY_THRESHOLD) {
            return ReviewPriorityEnum.MEDIUM;
        } else {
            return ReviewPriorityEnum.LOW;
        }
    }

    /**
     * 分析薄弱点
     * <p>
     * 按知识点统计错误情况，识别薄弱知识点：
     * 1. 按知识点分组统计题目
     * 2. 计算每个知识点的错误次数、未复习错题数
     * 3. 生成学习建议
     * 4. 按错误次数降序排列
     *
     * @param questionModels 错题列表
     * @return 薄弱点列表，按错误次数降序
     */
    @Override
    public List<WeakPointModel> analyzeWeakPoints(List<QuestionModel> questionModels) {
        // 按知识点统计错误
        Map<String, List<QuestionModel>> kpQuestions = new java.util.HashMap<>();

        for (QuestionModel q : questionModels) {
            if (q.getKnowledgePoints() != null) {
                for (String kp : q.getKnowledgePoints()) {
                    kpQuestions.computeIfAbsent(kp, k -> new ArrayList<>()).add(q);
                }
            }
        }

        // 计算薄弱点
        List<WeakPointModel> weakPointModels = new ArrayList<>();
        for (Map.Entry<String, List<QuestionModel>> entry : kpQuestions.entrySet()) {
            String kp = entry.getKey();
            List<QuestionModel> qs = entry.getValue();

            int errorCount = qs.stream()
                    .mapToInt(QuestionModel::getErrorCount)
                    .sum();

            int unreviewedCount = (int) qs.stream()
                    .filter(q -> q.getReviewCount() == 0)
                    .count();

            WeakPointModel wp = new WeakPointModel();
            wp.setKnowledgePoint(kp);
            wp.setErrorCount(errorCount);
            wp.setUnreviewedCount(unreviewedCount);
            wp.setRelatedQuestionIds(qs.stream().map(QuestionModel::getId).toList());
            wp.setSuggestion(generateSuggestion(kp, errorCount, unreviewedCount));

            weakPointModels.add(wp);
        }

        // 按错误次数排序
        weakPointModels.sort((a, b) -> b.getErrorCount() - a.getErrorCount());

        return weakPointModels;
    }

    /**
     * 生成组卷题目列表
     * <p>
     * 根据薄弱点分配题目数量：
     * 1. 计算总错误数
     * 2. 根据错误比例分配各知识点的题目数量
     * 3. 随机选择题目
     *
     * @param weakPointModels    薄弱点列表
     * @param questionCount 需要的题目数量
     * @return 题目ID列表
     */
    @Override
    public List<String> generatePaper(List<WeakPointModel> weakPointModels, int questionCount) {
        // 根据薄弱点分配题目数量
        List<String> result = new ArrayList<>();

        if (weakPointModels.isEmpty()) {
            return result;
        }

        int totalErrors = weakPointModels.stream()
                .mapToInt(WeakPointModel::getErrorCount)
                .sum();

        for (WeakPointModel wp : weakPointModels) {
            if (result.size() >= questionCount) break;

            // 根据错误比例分配题目
            int allocateCount = (int) Math.ceil(
                    (double) wp.getErrorCount() / totalErrors * questionCount
            );

            List<String> questionIds = wp.getRelatedQuestionIds();
            Collections.shuffle(questionIds);

            for (int i = 0; i < Math.min(allocateCount, questionIds.size()); i++) {
                if (result.size() >= questionCount) break;
                result.add(questionIds.get(i));
            }
        }

        return result;
    }

    private String generateSuggestion(String knowledgePoint, int errorCount, int unreviewedCount) {
        int totalQuestions = errorCount > 0 ? errorCount : 1;
        double unreviewedRate = (double) unreviewedCount / totalQuestions;

        if (unreviewedRate > 0.5) {
            return knowledgePoint + "有大量错题未复习，建议优先安排复习计划";
        } else if (errorCount >= 5) {
            return knowledgePoint + "错误次数较多，需要重点加强练习";
        } else {
            return knowledgePoint + "建议定期复习巩固，保持知识掌握";
        }
    }
}
