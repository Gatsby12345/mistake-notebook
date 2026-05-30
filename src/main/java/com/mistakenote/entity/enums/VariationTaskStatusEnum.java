package com.mistakenote.entity.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 变式题任务状态枚举
 * <p>
 * 定义变式题生成任务的各个状态：
 * - PENDING: 待处理，任务已创建等待执行
 * - RUNNING: 执行中，正在生成变式题
 * - COMPLETED: 已完成，所有变式题生成完毕
 * - FAILED: 失败，生成过程中发生错误
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Getter
@AllArgsConstructor
public enum VariationTaskStatusEnum {

    /**
     * 待处理：任务已提交，等待执行
     */
    PENDING("PENDING", "待处理"),

    /**
     * 执行中：正在生成变式题
     */
    RUNNING("RUNNING", "执行中"),

    /**
     * 已完成：所有变式题生成完毕
     */
    COMPLETED("COMPLETED", "已完成"),

    /**
     * 失败：生成过程中发生错误
     */
    FAILED("FAILED", "失败");

    /**
     * -- GETTER --
     * 获取状态代码（用于数据库存储）
     */
    private final String code;
    /**
     * -- GETTER --
     * 获取显示名称（用于日志和前端展示）
     */
    private final String displayName;

}
