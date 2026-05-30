package com.mistakenote.entity.param;

import lombok.Data;

/**
 * 删除错误记录请求参数
 */
@Data
public class DeleteErrorRecordRequest {

    /**
     * 错误记录ID
     */
    private String id;
}
