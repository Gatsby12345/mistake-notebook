package com.mistakenote.entity.param;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 变式题历史查询请求
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class VariationHistoryRequest {

    /**
     * 学科名称（可选）
     */
    private String subject;

    /**
     * 页码（从1开始）
     */
    @Min(value = 1, message = "页码至少为1")
    private Integer page = 1;

    /**
     * 每页大小
     */
    @Min(value = 1, message = "每页大小至少为1")
    @Max(value = 100, message = "每页大小最多为100")
    private Integer size = 10;
}
