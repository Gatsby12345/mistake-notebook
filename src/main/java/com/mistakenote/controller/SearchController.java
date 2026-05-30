package com.mistakenote.controller;

import com.mistakenote.entity.param.SearchByKnowledgePointParam;
import com.mistakenote.entity.param.SearchSimilarParam;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.entity.vo.SimilarQuestionVO;
import com.mistakenote.service.SearchAppService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 相似题检索 REST API 控制器
 * <p>
 * 提供基于语义的相似题检索功能，是 RAG（检索增强生成）的核心应用
 * <p>
 * 检索方式：
 * - 文本相似度检索：输入题目内容，查找语义相似的题目
 * - 知识点检索：按知识点标签查找相关题目
 *
 * @author mistake-note
 * @version 1.0.0
 * @see SearchAppService
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    @Resource
    private SearchAppService searchAppService;

    /**
     * 相似题语义检索
     * <p>
     * 输入题目内容或描述，返回语义最相似的题目列表
     *
     * @param request 检索请求，包含查询文本、返回数量等
     * @return 相似题目列表，按相似度排序
     */
    @PostMapping("/similar")
    public ResultEntity<List<SimilarQuestionVO>> searchSimilar(
            @Valid @RequestBody SearchSimilarParam request) {
        return ResultEntity.success(searchAppService.searchSimilar(request));
    }

    /**
     * 按知识点搜索
     * <p>
     * 检索包含指定知识点的所有题目
     *
     * @param request 搜索请求，包含知识点标签和返回数量
     * @return 相关题目列表
     */
    @PostMapping("/knowledge-point")
    public ResultEntity<List<SimilarQuestionVO>> searchByKnowledgePoint(
            @Valid @RequestBody SearchByKnowledgePointParam request) {
        return ResultEntity.success(searchAppService.searchByKnowledgePoint(request.getKp(), request.getTopK()));
    }
}
