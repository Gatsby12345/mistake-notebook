package com.mistakenote.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 变式题生成任务视图
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class VariationTaskVO {

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 原题ID
     */
    private String questionId;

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
