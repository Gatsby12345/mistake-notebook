package com.mistakenote.entity.param;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 分页查询请求参数
 */
@Data
public class PageQueryRequest {

    private String subject;

    @Min(value = 1, message = "页码必须大于等于1")
    private int page = 1;

    @Min(value = 1, message = "每页大小必须大于等于1")
    @Max(value = 100, message = "每页大小不能超过100")
    private int size = 10;

    public PageQueryRequest() {
    }

    public PageQueryRequest(String subject, int page, int size) {
        this.subject = subject;
        this.page = page;
        this.size = size;
    }
}
