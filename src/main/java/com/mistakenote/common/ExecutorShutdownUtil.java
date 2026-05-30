package com.mistakenote.common;

import com.mistakenote.common.constant.SystemConstants;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 执行器关闭工具类
 * <p>
 * 提供优雅的 ExecutorService 关闭方法，统一处理关闭超时和中断
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
public final class ExecutorShutdownUtil {

    private ExecutorShutdownUtil() {
        // 工具类禁止实例化
    }

    /**
     * 优雅关闭执行器（使用默认超时时间 5 秒）
     *
     * @param executor 执行器
     * @param name     执行器名称（用于日志）
     */
    public static void gracefulShutdown(ExecutorService executor, String name) {
        gracefulShutdown(executor, name, SystemConstants.EXECUTOR_SHUTDOWN_TIMEOUT,
                SystemConstants.EXECUTOR_SHUTDOWN_TIME_UNIT);
    }

    /**
     * 优雅关闭执行器
     * <p>
     * 1. 调用 shutdown() 等待现有任务完成
     * 2. 等待指定超时时间
     * 3. 超时未结束则调用 shutdownNow() 强制关闭
     * 4. 处理中断异常
     *
     * @param executor 执行器
     * @param name     执行器名称（用于日志）
     * @param timeout  超时时间
     * @param unit     时间单位
     */
    public static void gracefulShutdown(ExecutorService executor, String name,
                                        long timeout, TimeUnit unit) {
        if (executor == null || executor.isShutdown()) {
            return;
        }

        log.info("正在关闭 {}...", name);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(timeout, unit)) {
                log.warn("{} 未在 {} {} 内完成，强制关闭", name, timeout, unit);
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            log.warn("关闭 {} 时被中断，强制关闭", name);
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("{} 已关闭", name);
    }
}
