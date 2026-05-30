package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 变式题DO
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class VariationDO {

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
}
