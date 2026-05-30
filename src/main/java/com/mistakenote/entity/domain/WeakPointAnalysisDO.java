package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 薄弱点分析结果DO
 * <p>
 * 存储AI分析的薄弱点结果，用于快速查询展示
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class WeakPointAnalysisDO {

    /**
     * 主键ID
     */
    private String id;

    /**
     * 学科名称，如数学、物理、化学
     */
    private String subject;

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
     * 相关错题ID列表，JSON字符串
     */
    private String relatedQuestionIds;

    /**
     * 学习建议
     */
    private String suggestion;

    /**
     * 分析时间
     */
    private LocalDateTime analysisTime;
}
