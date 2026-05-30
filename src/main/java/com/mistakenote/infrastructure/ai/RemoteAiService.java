package com.mistakenote.infrastructure.ai;

import com.mistakenote.entity.enums.ErrorTypeEnum;
import com.mistakenote.entity.model.QuestionTagModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 远程 AI 服务实现（预留 Python 服务接口）
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "remote")
public class RemoteAiService implements AiServiceClient {

    /**
     * 自动标注题目标签（远程调用）
     * <p>
     * 调用远程 AI 服务识别题目的学科、难度、知识点等标签
     *
     * @param questionText 题目文本
     * @return 标签模型；失败时返回 null
     */
    @Override
    public QuestionTagModel autoTag(String questionText) {
        return null;
    }

    /**
     * 分类错误类型（远程调用）
     * <p>
     * 调用远程 AI 服务判断错误原因类型
     *
     * @param question    题目文本
     * @param wrongAnswer 错误答案
     * @param userNote    用户备注
     * @return 错误类型枚举；失败时返回 OTHER
     */
    @Override
    public ErrorTypeEnum classifyError(String question, String wrongAnswer, String userNote) {
        return null;
    }

    /**
     * 生成变式题（远程调用）
     * <p>
     * 调用远程 AI 服务生成相似变式题
     *
     * @param questionText 原题文本
     * @param count        生成数量
     * @return 变式题列表；失败时返回空列表
     */
    @Override
    public List<QuestionWithAnswer> generateVariations(String questionText, String subject, int count) {
        return null;
    }

    /**
     * 比对两道题是否是同一道题（远程调用）
     * <p>
     * 远程服务暂未实现，返回保守结果（认为不同题）
     *
     * @param newQuestion      新题目
     * @param existingQuestion 已有题目
     * @return 比对结果，当前固定返回不同题
     */
    @Override
    public QuestionComparisonResult compareQuestions(String newQuestion, String existingQuestion) {
        return null;
    }

    /**
     * 批量生成学习建议（远程调用）
     * <p>
     * 远程服务暂未实现，返回空 Map
     *
     * @param weakPointsBySubject 按学科分组的薄弱点
     * @return 空 Map
     */
    @Override
    public Map<String, String> batchGenerateSuggestions(Map<String, List<WeakPointSuggestionRequest>> weakPointsBySubject) {
        return Map.of();
    }
}
