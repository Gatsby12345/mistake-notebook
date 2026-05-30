package com.mistakenote.infrastructure.rag;

import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.param.SearchSimilarParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 远程 RAG 服务实现（预留 Python 服务接口）
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "remote")
public class RemoteRagService implements RagService {

    /**
     * 相似题检索（远程调用）
     * <p>
     * 调用远程 RAG 服务进行语义检索
     *
     * @param param 检索参数
     * @return 相似题目列表；失败时返回空列表
     */
    @Override
    public List<SimilarQuestion> searchSimilar(SearchSimilarParam param) {
        return null;
    }

    /**
     * 索引错题（远程调用）
     * <p>
     * 调用远程 RAG 服务建立向量索引
     *
     * @param questionModel 错题对象
     */
    @Override
    public void indexQuestion(QuestionModel questionModel) {
    }

    /**
     * 删除索引（远程调用）
     * <p>
     * 调用远程 RAG 服务删除向量索引
     *
     * @param questionId 错题ID
     */
    @Override
    public void deleteIndex(String questionId) {
    }

    /**
     * 按知识点搜索（远程调用）
     * <p>
     * 调用远程 RAG 服务按知识点检索
     *
     * @param knowledgePoint 知识点标签
     * @param topK           返回数量
     * @return 相关题目列表；失败时返回空列表
     */
    @Override
    public List<SimilarQuestion> searchByKnowledgePoint(String knowledgePoint, int topK) {
        return null;
    }
}
