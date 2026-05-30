package com.mistakenote.infrastructure.rag;

import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.param.SearchSimilarParam;

import java.util.List;

/**
 * RAG（检索增强生成）服务接口
 *
 * 提供基于向量数据库的语义检索能力，是智能错题本的核心功能之一
 *
 * 主要功能：
 * - 相似题检索：基于语义相似度查找相关题目
 * - 知识点检索：按知识点查找相关题目
 * - 向量索引管理：题目的增删索引
 *
 * 实现方式：
 * - 本地模式：使用 Spring AI + MILVUS Vector
 * - 远程模式：调用 Python 向量服务（预留扩展）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see com.mistakenote.infrastructure.rag.LocalRagService
 * @see com.mistakenote.infrastructure.rag.RemoteRagService
 */
public interface RagService {

    /**
     * 相似题语义检索
     *
     * 基于向量相似度搜索语义相近的题目
     * @return 相似题目列表，按相似度排序
     */
    List<SimilarQuestion> searchSimilar(SearchSimilarParam request);

    /**
     * 向量化并存储题目
     *
     * 将题目内容转换为向量并存储到向量数据库
     *
     * @param questionModel 要索引的题目
     */
    void indexQuestion(QuestionModel questionModel);

    /**
     * 删除题目索引
     *
     * @param questionId 题目 ID
     */
    void deleteIndex(String questionId);

    /**
     * 按知识点检索
     *
     * 检索包含指定知识点的相关题目
     *
     * @param knowledgePoint 知识点标签
     * @param topK           返回结果数量
     * @return 相关题目列表
     */
    List<SimilarQuestion> searchByKnowledgePoint(String knowledgePoint, int topK);

    /**
     * 相似题目检索结果
     *
     * @param questionId      题目 ID
     * @param questionText    题目内容
     * @param subject         学科
     * @param knowledgePoints 知识点列表
     * @param type            题型
     * @param difficulty      难度
     * @param similarityScore 相似度分数（0-1）
     */
    record SimilarQuestion(String questionId, String questionText, String subject,
                          List<String> knowledgePoints, String type, Integer difficulty,
                          Double similarityScore) {
    }
}
