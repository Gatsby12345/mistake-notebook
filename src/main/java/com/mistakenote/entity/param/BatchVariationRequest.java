package com.mistakenote.entity.param;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量生成变式题请求
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class BatchVariationRequest {

    /**
     * 错题ID列表
     */
    @NotEmpty(message = "错题ID列表不能为空")
    private List<String> questionIds;

    /**
     * 每题生成数量
     */
    @NotNull(message = "每题生成数量不能为空")
    @Min(value = 1, message = "每题生成数量至少为1")
    @Max(value = 5, message = "每题生成数量最多为5")
    private Integer countPerQuestion;
}
