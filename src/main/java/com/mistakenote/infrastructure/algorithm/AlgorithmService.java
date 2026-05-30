package com.mistakenote.infrastructure.algorithm;

import com.mistakenote.entity.model.WeakPointModel;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.enums.ReviewPriorityEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 算法服务接口
 *
 * 提供智能错题本的核心算法能力，包括：
 * - 艾宾浩斯遗忘曲线复习时间计算
 * - 复习优先级评估
 * - 薄弱点聚类分析
 * - 智能组卷
 *
 * 实现方式：
 * - 本地模式：Java 实现
 * - 远程模式：调用 Python 算法服务（预留扩展，可使用更复杂的机器学习算法）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see com.mistakenote.infrastructure.algorithm.LocalAlgorithmService
 * @see com.mistakenote.infrastructure.algorithm.RemoteAlgorithmService
 */
public interface AlgorithmService {

    /**
     * 计算下次复习时间
     *
     * 基于艾宾浩斯遗忘曲线计算下次复习的最佳时间
     *
     * 算法说明：
     * - 基础间隔：1, 2, 4, 7, 15, 30 天
     * - 错误次数越多，间隔越短
     * - 公式：interval = baseInterval / (1 + errorCount * 0.3)
     *
     * @param errorCount  错误次数
     * @param reviewCount 已复习次数
     * @return 下次复习时间
     */
    LocalDateTime calculateNextReview(int errorCount, int reviewCount);

    /**
     * 计算复习优先级
     *
     * 根据错题的错误次数、复习次数等因素评估优先级
     *
     * @param questionModel 题目
     * @return 优先级（HIGH/MEDIUM/LOW）
     */
    ReviewPriorityEnum calculatePriority(QuestionModel questionModel);

    /**
     * 薄弱点聚类分析
     *
     * 分析用户的错题分布，找出薄弱知识点
     *
     * 分析维度：
     * - 错误次数统计
     * - 掌握率计算
     * - 关联题目汇总
     *
     * @param questionModels 错题列表
     * @return 薄弱点列表，按错误次数降序排列
     */
    List<WeakPointModel> analyzeWeakPoints(List<QuestionModel> questionModels);

    /**
     * 智能组卷
     *
     * 根据薄弱点自动生成复习试卷
     *
     * 组卷策略：
     * - 优先选择薄弱知识点相关题目
     * - 根据错误比例分配题目数量
     * - 避免重复选择已掌握的题目
     *
     * @param weakPointModels    薄弱点列表
     * @param questionCount 试卷题目数量
     * @return 选中的题目 ID 列表
     */
    List<String> generatePaper(List<WeakPointModel> weakPointModels, int questionCount);
}
