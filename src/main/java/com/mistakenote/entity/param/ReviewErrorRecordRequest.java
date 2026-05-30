package com.mistakenote.entity.param;

import lombok.Data;

/**
 * 标记错误记录为已复习请求参数
 */
@Data
public class ReviewErrorRecordRequest {

    /**
     * 错误记录ID
     */
    private String id;
}
