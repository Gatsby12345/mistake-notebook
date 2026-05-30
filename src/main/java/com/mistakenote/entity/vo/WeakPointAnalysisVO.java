package com.mistakenote.entity.vo;

import lombok.Data;

import java.util.List;

@Data
public class WeakPointAnalysisVO {

    /**
     * 知识点名称
     */
    private String knowledgePoint;

    /**
     * 错误次数
     */
    private Integer errorCount;

    /**
     * 未复习错题数
     */
    private Integer unreviewedCount;

    /**
     * 相关题目ID列表
     */
    private List<String> relatedQuestionIds;

    /**
     * 学习建议
     */
    private String suggestion;
}
