package com.mistakenote.infrastructure.algorithm;

import com.mistakenote.entity.model.WeakPointModel;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.enums.ReviewPriorityEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 远程算法服务实现（预留 Python 服务接口）
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "remote")
public class RemoteAlgorithmService implements AlgorithmService {

    /**
     * 计算下次复习时间（远程调用）
     * <p>
     * 调用远程算法服务计算下次复习时间
     *
     * @param errorCount  错误次数
     * @param reviewCount 已复习次数
     * @return 下次复习时间；失败时返回明天
     */
    @Override
    public LocalDateTime calculateNextReview(int errorCount, int reviewCount) {
        return null;
    }

    /**
     * 计算复习优先级（远程调用）
     * <p>
     * 调用远程算法服务计算复习优先级
     *
     * @param questionModel 错题对象
     * @return 优先级枚举；失败时返回 MEDIUM
     */
    @Override
    public ReviewPriorityEnum calculatePriority(QuestionModel questionModel) {
        return null;
    }

    /**
     * 分析薄弱点（远程调用）
     * <p>
     * 调用远程算法服务分析薄弱知识点
     *
     * @param questionModels 错题列表
     * @return 薄弱点列表；失败时返回空列表
     */
    @Override
    public List<WeakPointModel> analyzeWeakPoints(List<QuestionModel> questionModels) {
        return null;
    }

    /**
     * 生成组卷题目列表（远程调用）
     * <p>
     * 调用远程算法服务生成组卷题目
     *
     * @param weakPointModels    薄弱点列表
     * @param questionCount 需要的题目数量
     * @return 题目ID列表；失败时返回空列表
     */
    @Override
    public List<String> generatePaper(List<WeakPointModel> weakPointModels, int questionCount) {
        return null;
    }
}
