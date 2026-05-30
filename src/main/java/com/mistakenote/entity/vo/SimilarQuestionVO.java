package com.mistakenote.entity.vo;

import lombok.Data;

import java.util.List;

@Data
public class SimilarQuestionVO {

    /**
     * 题目ID
     */
    private String id;

    /**
     * 题目文本内容
     */
    private String questionText;

    /**
     * 学科
     */
    private String subject;

    /**
     * 知识点列表
     */
    private List<String> knowledgePoints;

    /**
     * 题目类型
     */
    private String type;

    /**
     * 难度等级
     */
    private Integer difficulty;

    /**
     * 相似度分数：0.0-1.0
     */
    private Double similarityScore;

    /**
     * 匹配原因
     */
    private String matchReason;
}
