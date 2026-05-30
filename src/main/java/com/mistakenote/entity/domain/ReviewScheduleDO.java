package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewScheduleDO {

    /**
     * 复习计划ID
     */
    private String id;

    /**
     * 关联的题目ID
     */
    private String questionId;

    /**
     * 计划复习时间
     */
    private LocalDateTime scheduledTime;

    /**
     * 优先级：HIGH/MEDIUM/LOW
     */
    private String priority;

    /**
     * 推荐原因
     */
    private String reason;

    /**
     * 是否已完成：0-否，1-是
     */
    private Integer isCompleted;

    /**
     * 完成时间
     */
    private LocalDateTime completedTime;
}
