package com.mistakenote.entity.domain;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ErrorRecordDO {

    /**
     * 错误记录ID
     */
    private String id;

    /**
     * 关联的题目ID
     */
    private String questionId;

    /**
     * 错误答案
     */
    private String wrongAnswer;

    /**
     * 错误类型
     */
    private String errorType;

    /**
     * 错误原因
     */
    private String errorReason;

    /**
     * 用户备注
     */
    private String userNote;

    /**
     * 错误发生时间
     */
    private LocalDateTime errorTime;

    /**
     * 是否已复习：0-否，1-是
     */
    private Integer isReviewed;

    /**
     * 复习时间
     */
    private LocalDateTime reviewTime;
}
