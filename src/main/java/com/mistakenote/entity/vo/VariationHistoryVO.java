package com.mistakenote.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 变式题历史视图对象
 * <p>
 * 包含原题信息的变式题展示对象
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class VariationHistoryVO {

    /**
     * 变式题ID
     */
    private String id;

    /**
     * 关联任务ID
     */
    private String taskId;

    /**
     * 原题ID
     */
    private String questionId;

    /**
     * 变式题内容
     */
    private String variationText;

    /**
     * 变式题答案
     */
    private String answer;

    /**
     * 难度 1-5
     */
    private Integer difficulty;

    /**
     * 序号（在同一批中的顺序）
     */
    private Integer sequenceNum;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 原题内容（摘要）
     */
    private String originalQuestionText;

    /**
     * 学科名称
     */
    private String subject;

    /**
     * 知识点列表
     */
    private List<String> knowledgePoints;
}
