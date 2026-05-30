package com.mistakenote.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ReviewScheduleVO {

    /**
     * 复习计划ID
     */
    private String id;

    /**
     * 关联的题目ID
     */
    private String questionId;

    /**
     * 题目文本内容
     */
    private String questionText;

    /**
     * 学科
     */
    private String subject;

    /**
     * 计划复习时间
     */
    private LocalDateTime scheduledTime;

    /**
     * 优先级
     */
    private String priority;

    /**
     * 推荐原因
     */
    private String reason;

    /**
     * 是否已完成
     */
    private Boolean isCompleted;

    /**
     * 完成时间
     */
    private LocalDateTime completedTime;
}
