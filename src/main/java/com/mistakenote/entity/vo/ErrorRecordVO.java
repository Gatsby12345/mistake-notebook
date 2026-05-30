package com.mistakenote.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 错误记录响应
 * <p>
 * 返回单次错误的详细信息
 */
@Data
public class ErrorRecordVO {

    /**
     * 错误记录ID
     */
    private String id;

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
     * 是否已复习
     */
    private Boolean isReviewed;

    /**
     * 复习时间
     */
    private LocalDateTime reviewTime;
}
