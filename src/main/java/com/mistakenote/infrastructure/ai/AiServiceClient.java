package com.mistakenote.infrastructure.ai;

import com.mistakenote.entity.enums.ErrorTypeEnum;
import com.mistakenote.entity.model.QuestionTagModel;

import java.util.List;
import java.util.Map;

/**
 * AI 服务客户端接口
 *
 * 提供大模型相关的 AI 能力，包括：
 * - 知识点自动标注
 * - 错误原因智能分类
 * - 变式题生成
 * - 学习建议生成
 *
 * 实现方式：
 * - 本地模式：Spring AI + 百度千帆 API
 * - 远程模式：调用 Python AI 服务（预留扩展）
 *
 * 使用模型：
 * - Embedding：百度千帆 text-embedding-v3
 * - Chat：通过百度千帆调用（兼容 OpenAI 格式）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see LocalAiService
 * @see RemoteAiService
 */
public interface AiServiceClient {

    /**
     * 知识点自动标注
     *
     * 分析题目内容，自动提取知识点标签
     *
     * 示例：
     * 输入：f(x) = x² - 2x + 3 在[0,3]上的最值
     * 输出：["二次函数", "最值问题", "区间讨论"]
     *
     * @param questionText 题目文本
     * @return 知识点标签列表
     */
    QuestionTagModel autoTag(String questionText);

    /**
     * 错误原因分类
     *
     * 根据题目、错误答案和用户备注，自动分类错误类型
     *
     * 分类类型：
     * - CARELESS - 粗心
     * - CONCEPT_CONFUSION - 概念混淆
     * - WRONG_METHOD - 方法错误
     * - CALCULATION_ERROR - 计算错误
     * - NO_IDEA - 完全不会
     * - MISREAD_QUESTION - 审题错误
     *
     * @param question    题目
     * @param wrongAnswer 错误答案
     * @param userNote    用户备注
     * @return 错误类型
     */
    ErrorTypeEnum classifyError(String question, String wrongAnswer, String userNote);

    /**
     * 题目与答案的组合
     *
     * @param question 题目内容
     * @param answer   答案内容
     */
    record QuestionWithAnswer(String question, String answer) {
    }

    /**
     * 生成变式题
     *
     * 基于原题生成难度递增的相似变式题目，同时生成答案
     *
     * 变式策略：
     * - 保持核心知识点不变
     * - 改变参数或形式
     * - 难度递增
     *
     * @param questionText 原题
     * @param subject      学科（如 MATH, PHYSICS 等）
     * @param count        生成数量
     * @return 变式题列表（包含题目和答案）
     */
    List<QuestionWithAnswer> generateVariations(String questionText, String subject, int count);

    /**
     * 批量生成学习建议
     *
     * 针对多个薄弱知识点一次性生成个性化学习建议，按学科分组处理
     *
     * @param weakPointsBySubject 按学科分组的薄弱点，Key=学科，Value=该学科的薄弱点列表
     * @return 知识点 -> 建议的映射
     */
    Map<String, String> batchGenerateSuggestions(Map<String, List<WeakPointSuggestionRequest>> weakPointsBySubject);

    /**
     * 薄弱点建议请求
     *
     * @param knowledgePoint 知识点名称
     * @param errorCount     错误次数
     * @param subject        学科
     */
    record WeakPointSuggestionRequest(String knowledgePoint, int errorCount, String subject) {
    }

    /**
     * 题目与解答的分割结果
     *
     * @param question  纯题目内容
     * @param solution  解答过程（可能为空）
     * @param hasAnswer 是否包含解答
     */
    record QuestionSolutionSplit(String question, String solution, boolean hasAnswer) {
    }

    /**
     * 判断两道题是否是同一道题
     *
     * 用于重复题目检测，当用户上传新图片时，判断是否与已有题目重复
     *
     * 判断标准：
     * - 核心问题是否一致（数学表达式、物理情境等）
     * - 数字/参数变化是否属于同一道题
     * - 题型和知识点是否匹配
     *
     * @param newQuestion     新题目的文本内容（OCR识别结果）
     * @param existingQuestion 已有题目的文本内容
     * @return 比对结果，包含是否相同、置信度、判断原因
     */
    QuestionComparisonResult compareQuestions(String newQuestion, String existingQuestion);

    /**
     * 题目比对结果
     *
     * @param isSameQuestion 是否是同一道题
     * @param confidence     置信度（0-1），越高表示越确定
     * @param reason         判断原因的简要说明
     */
    record QuestionComparisonResult(boolean isSameQuestion, double confidence, String reason) {
    }
}
