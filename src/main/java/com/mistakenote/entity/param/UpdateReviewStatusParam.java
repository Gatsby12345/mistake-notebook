package com.mistakenote.entity.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新复习状态请求
 * <p>
 * 用于标记复习计划已完成
 */
@Data
public class UpdateReviewStatusParam {

    /**
     * 复习计划ID
     */
    @NotBlank(message = "复习计划ID不能为空")
    private String scheduleId;

    /**
     * 是否回答正确
     */
    private Boolean isCorrect = true;

    /**
     * 复习笔记
     */
    private String note;
}
