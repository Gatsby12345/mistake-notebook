package com.mistakenote.common.constant;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 系统常量定义
 * <p>
 * 集中管理全站静态常量，按功能模块分区
 *
 * @author mistake-note
 * @version 1.0.0
 */
public final class SystemConstants {

    private SystemConstants() {
        // 工具类禁止实例化
    }

    // ==================== 文件上传常量 ====================

    /**
     * 允许上传的图片类型
     */
    public static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/jpg"
    );

    /**
     * 最大图片文件大小：10MB
     */
    public static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024;

    /**
     * 文件名最大长度
     */
    public static final int MAX_FILENAME_LENGTH = 200;

    // ==================== SSE 流式处理常量 ====================

    /**
     * SSE 节流间隔（毫秒）
     */
    public static final long SSE_THROTTLE_MS = 200;

    /**
     * SSE 连接超时（5分钟）
     */
    public static final long SSE_TIMEOUT_MS = 300_000L;

    // ==================== 算法常量 ====================

    /**
     * 艾宾浩斯遗忘曲线复习间隔（天）
     */
    public static final int[] EBBS_FORGETTING_CURVE_INTERVALS = {1, 2, 4, 7, 15, 30};

    /**
     * 默认复习间隔配置字符串
     */
    public static final String DEFAULT_REVIEW_INTERVALS_STR = "1,2,4,7,15,30";

    /**
     * 优先级计算：错误次数权重
     */
    public static final int PRIORITY_ERROR_COUNT_WEIGHT = 10;

    /**
     * 优先级计算：复习次数权重
     */
    public static final int PRIORITY_REVIEW_COUNT_WEIGHT = 5;

    /**
     * 高优先级阈值
     */
    public static final int HIGH_PRIORITY_THRESHOLD = 20;

    /**
     * 中优先级阈值
     */
    public static final int MEDIUM_PRIORITY_THRESHOLD = 10;

    // ==================== 线程池常量 ====================

    /**
     * 执行器关闭默认超时时间
     */
    public static final long EXECUTOR_SHUTDOWN_TIMEOUT = 5;

    /**
     * 执行器关闭默认时间单位
     */
    public static final TimeUnit EXECUTOR_SHUTDOWN_TIME_UNIT = TimeUnit.SECONDS;

    // ==================== JSON 常量 ====================

    /**
     * 空 JSON 数组字符串
     */
    public static final String EMPTY_JSON_ARRAY = "[]";
}
