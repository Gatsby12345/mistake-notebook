package com.mistakenote.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 相似度阈值配置属性
 * <p>
 * 集中管理相似度相关阈值配置，支持通过 application.yml 动态调整
 * <p>
 * 配置项：
 * - mistake-notebook.similarity.threshold-default: 默认相似度阈值（向量检索）
 * - mistake-notebook.similarity.threshold-high: 高相似度阈值（触发AI深度比对）
 * - mistake-notebook.similarity.comparison-confidence: AI比对置信度阈值
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Component
@ConfigurationProperties(prefix = "mistake-notebook.similarity")
public class SimilarityProperties {

    /**
     * 默认相似度阈值（向量检索）
     * <p>
     * 用于初步筛选相似题目的阈值，值域 [0.0, 1.0]
     * 默认值：0.8
     */
    private double thresholdDefault = 0.8;

    /**
     * 高相似度阈值（触发AI深度比对）
     * <p>
     * 当向量相似度超过此阈值时，触发AI深度比对确认是否为同一题
     * 值域 [0.0, 1.0]，应高于 thresholdDefault
     * 默认值：0.85
     */
    private double thresholdHigh = 0.85;

    /**
     * AI比对置信度阈值
     * <p>
     * AI比对结果中，置信度超过此阈值才认为是同一题
     * 值域 [0.0, 1.0]
     * 默认值：0.8
     */
    private double comparisonConfidence = 0.8;
}
