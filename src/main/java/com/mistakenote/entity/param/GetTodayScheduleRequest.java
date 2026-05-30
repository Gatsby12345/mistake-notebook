package com.mistakenote.entity.param;

import lombok.Data;

/**
 * 获取今日复习计划请求参数
 */
@Data
public class GetTodayScheduleRequest {

    /**
     * 学科代码（可选，为空时查询全部）
     */
    private String subject;
}
