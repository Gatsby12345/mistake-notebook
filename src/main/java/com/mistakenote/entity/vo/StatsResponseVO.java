package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统计数据响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsResponseVO {

    /**
     * 总错题数
     */
    private Integer totalProblems;

    /**
     * 今日待复习数量
     */
    private Integer todayReviewCount;
}
