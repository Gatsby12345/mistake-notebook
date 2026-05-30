package com.mistakenote.entity.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 获取错题详情请求参数
 */
@Data
public class GetQuestionRequest {

    /**
     * 错题ID
     */
    @NotBlank(message = "题目ID不能为空")
    private String id;
}
