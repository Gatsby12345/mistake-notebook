package com.mistakenote.entity.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 删除错题请求参数
 */
@Data
public class DeleteQuestionRequest {

    /**
     * 错题ID
     */
    @NotBlank(message = "题目ID不能为空")
    private String id;
}
