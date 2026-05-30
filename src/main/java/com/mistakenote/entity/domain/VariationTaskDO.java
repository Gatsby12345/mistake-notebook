package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 变式题生成任务DO
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class VariationTaskDO {

    /**
     * 任务ID
     */
    private String id;

    /**
     * 原题ID
     */
    private String questionId;

    /**
     * 批量任务ID（批量生成时设置）
     */
    private String batchId;

    /**
     * 生成数量
     */
    private Integer count;

    /**
     * 任务状态: PENDING/RUNNING/COMPLETED/FAILED
     */
    private String status;

    /**
     * 总进度 0-100
     */
    private Integer progress;

    /**
     * 当前阶段
     */
    private String currentStage;

    /**
     * 状态描述
     */
    private String message;

    /**
     * 实际生成数量
     */
    private Integer resultCount;

    /**
     * 错误信息（失败时）
     */
    private String errorMsg;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 开始执行时间
     */
    private LocalDateTime startedAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;
}
