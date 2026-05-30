package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 统计数据 VO
 * <p>
 * 包含系统整体统计数据
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsVO {

    /**
     * 总错题数
     */
    private Long totalQuestions;

    /**
     * 总错误次数
     */
    private Long totalErrors;

    /**
     * 待复习数量
     */
    private Long pendingReviews;

    /**
     * 学科分布
     */
    private Map<String, Long> subjectDistribution;
}
