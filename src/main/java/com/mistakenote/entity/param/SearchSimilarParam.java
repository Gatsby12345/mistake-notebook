package com.mistakenote.entity.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 相似题检索请求
 * <p>
 * 用于基于语义相似度检索相关题目
 */
@Data
public class SearchSimilarParam {

    /**
     * 搜索查询内容
     */
    @NotBlank(message = "搜索内容不能为空")
    private String query;

    /**
     * 返回结果数量上限
     */
    private Integer topK = 5;

    /**
     * 学科筛选
     */
    private String subject;

    /**
     * 知识点筛选
     */
    private List<String> knowledgePoints;

    /**
     * 相似度阈值
     */
    private Double similarityThreshold = 0.7;
}
