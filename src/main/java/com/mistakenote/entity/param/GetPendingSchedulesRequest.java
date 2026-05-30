package com.mistakenote.entity.param;

import lombok.Data;

/**
 * 获取待复习计划请求参数
 */
@Data
public class GetPendingSchedulesRequest {

    /**
     * 学科代码（可选，为空时查询全部）
     */
    private String subject;
}
