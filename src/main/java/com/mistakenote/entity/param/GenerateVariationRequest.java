package com.mistakenote.entity.param;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 生成变式题请求
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class GenerateVariationRequest {

    /**
     * 错题ID
     */
    @NotBlank(message = "错题ID不能为空")
    private String questionId;

    /**
     * 生成数量
     */
    @NotNull(message = "生成数量不能为空")
    @Min(value = 1, message = "生成数量至少为1")
    @Max(value = 5, message = "生成数量最多为5")
    private Integer count;
}
