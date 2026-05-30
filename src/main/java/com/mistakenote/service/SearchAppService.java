package com.mistakenote.service;

import com.mistakenote.common.BatchQueryUtil;
import com.mistakenote.entity.param.SearchSimilarParam;
import com.mistakenote.entity.vo.SimilarQuestionVO;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.infrastructure.rag.RagService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 搜索应用服务
 * <p>
 * 提供相似题检索和知识点检索功能
 *
 * @author mistake-note
 * @version 1.0.0
 * @see RagService
 */
@Slf4j
@Service
public class SearchAppService {

    @Resource
    private RagService ragService;

    @Resource
    private QuestionMapper questionMapper;

    /**
     * 相似题检索
     *
     * @param request 检索请求
     * @return 相似题目列表
     */
    public List<SimilarQuestionVO> searchSimilar(SearchSimilarParam request) {
        List<RagService.SimilarQuestion> results = ragService.searchSimilar(request);

        return toSimilarQuestionResponseList(results);
    }

    /**
     * 按知识点搜索
     *
     * @param knowledgePoint 知识点
     * @param topK           返回数量
     * @return 相关题目列表
     */
    public List<SimilarQuestionVO> searchByKnowledgePoint(String knowledgePoint, int topK) {
        List<RagService.SimilarQuestion> results = ragService.searchByKnowledgePoint(knowledgePoint, topK);

        return toSimilarQuestionResponseList(results);
    }

    /**
     * 批量转换为相似题响应（解决N+1查询问题）
     */
    private List<SimilarQuestionVO> toSimilarQuestionResponseList(List<RagService.SimilarQuestion> similarQuestions) {
        if (similarQuestions == null || similarQuestions.isEmpty()) {
            return List.of();
        }

        // 批量查询题目详情，避免N+1问题
        List<String> questionIds = BatchQueryUtil.extractIds(
                similarQuestions, RagService.SimilarQuestion::questionId);
        Map<String, QuestionDO> questionMap = BatchQueryUtil.toMap(
                questionIds, questionMapper::selectByIds, QuestionDO::getId);

        return similarQuestions.stream()
                .map(sq -> toSimilarQuestionResponse(sq, questionMap.get(sq.questionId())))
                .filter(vo -> vo.getId() != null)
                .toList();
    }

    private SimilarQuestionVO toSimilarQuestionResponse(RagService.SimilarQuestion sq, QuestionDO entity) {
        SimilarQuestionVO response = new SimilarQuestionVO();
        response.setId(sq.questionId());
        response.setQuestionText(sq.questionText());
        response.setSubject(sq.subject());
        response.setKnowledgePoints(sq.knowledgePoints());
        response.setType(sq.type());
        response.setDifficulty(sq.difficulty());
        response.setSimilarityScore(sq.similarityScore());

        // 使用批量查询的结果
        if (entity != null) {
            response.setQuestionText(entity.getQuestionText());
        }

        return response;
    }
}
