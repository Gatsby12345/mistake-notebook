package com.mistakenote.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mistakenote.entity.vo.BatchVariationProgressEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import com.mistakenote.common.ExecutorShutdownUtil;

import java.time.Duration;
import java.util.concurrent.*;

/**
 * 批量任务进度管理器
 * <p>
 * 管理批量变式题生成任务的进度状态，提供以下功能：
 * - 缓存批量任务进度（使用 Caffeine）
 * - 共享调度器更新进度（避免每个连接创建一个线程）
 * - 事件驱动推送（任务状态变化时主动推送）
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Component
public class BatchProgressManager {

    /**
     * 批量任务进度缓存
     * key: batchId, value: 当前进度事件
     */
    private final Cache<String, BatchVariationProgressEvent> progressCache =
            Caffeine.newBuilder()
                    .expireAfterWrite(Duration.ofMinutes(30))
                    .maximumSize(1000)
                    .build();

    /**
     * 活跃批量任务集合
     * key: batchId, value: 任务元数据
     */
    private final ConcurrentHashMap<String, BatchTaskMetadata> activeTasks = new ConcurrentHashMap<>();

    /**
     * 共享调度器（单线程处理所有批量任务进度更新）
     */
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "batch-progress-scheduler");
        t.setDaemon(true);
        return t;
    });

    /**
     * 批量任务元数据
     */
    private record BatchTaskMetadata(
            String batchId,
            int totalTasks,
            long startTime,
            ScheduledFuture<?> scheduledFuture
    ) {
    }

    /**
     * 注册批量任务
     * <p>
     * 启动共享调度器定期更新进度
     *
     * @param batchId    批量任务ID
     * @param totalTasks 总任务数
     */
    public void registerBatch(String batchId, int totalTasks) {
        if (activeTasks.containsKey(batchId)) {
            log.debug("批量任务已注册: {}", batchId);
            return;
        }

        // 初始化进度
        BatchVariationProgressEvent initialProgress = BatchVariationProgressEvent.of(
                BatchVariationProgressEvent.Stage.PENDING,
                0,
                "批量任务已提交，等待执行...",
                0,
                totalTasks,
                0,
                0
        );
        progressCache.put(batchId, initialProgress);

        // 启动定期更新任务（每 500ms 检查一次）
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(
                () -> updateProgress(batchId),
                500,
                500,
                TimeUnit.MILLISECONDS
        );

        activeTasks.put(batchId, new BatchTaskMetadata(batchId, totalTasks, System.currentTimeMillis(), future));
        log.info("批量任务已注册: {}, 总任务数: {}", batchId, totalTasks);
    }

    /**
     * 更新任务进度
     * <p>
     * 由调度器定期调用，查询数据库并更新缓存
     *
     * @param batchId 批量任务ID
     */
    private void updateProgress(String batchId) {
        BatchTaskMetadata metadata = activeTasks.get(batchId);
        if (metadata == null) {
            return;
        }

        try {
            // 通过回调获取最新进度
            BatchVariationProgressEvent currentProgress = progressCache.getIfPresent(batchId);
            if (currentProgress == null) {
                return;
            }

            // 检查任务是否完成
            if (currentProgress.getStage() == BatchVariationProgressEvent.Stage.COMPLETED
                    || currentProgress.getStage() == BatchVariationProgressEvent.Stage.FAILED) {
                // 任务已完成，停止调度
                ScheduledFuture<?> future = activeTasks.remove(batchId).scheduledFuture();
                future.cancel(false);
                log.debug("批量任务已完成，停止调度: {}", batchId);
            }
        } catch (Exception e) {
            log.warn("更新批量任务进度失败: {}", batchId, e);
        }
    }

    /**
     * 更新进度缓存
     * <p>
     * 由外部调用（如任务生成服务），主动推送进度变化
     *
     * @param batchId  批量任务ID
     * @param progress 进度事件
     */
    public void updateProgress(String batchId, BatchVariationProgressEvent progress) {
        progressCache.put(batchId, progress);
    }

    /**
     * 获取当前进度
     *
     * @param batchId 批量任务ID
     * @return 进度事件，不存在返回 null
     */
    public BatchVariationProgressEvent getProgress(String batchId) {
        return progressCache.getIfPresent(batchId);
    }

    /**
     * 标记任务完成
     *
     * @param batchId        批量任务ID
     * @param completedCount 完成数量
     * @param errorCount     错误数量
     */
    public void markCompleted(String batchId, int completedCount, int errorCount) {
        // 先移除并获取元数据，避免重复 remove 导致 NPE
        BatchTaskMetadata metadata = activeTasks.remove(batchId);
        int totalTasks = metadata != null ? metadata.totalTasks() : 0;

        BatchVariationProgressEvent completedEvent = BatchVariationProgressEvent.completed(
                totalTasks, completedCount, errorCount
        );
        progressCache.put(batchId, completedEvent);

        // 停止调度
        if (metadata != null) {
            metadata.scheduledFuture().cancel(false);
        }

        log.info("批量任务标记完成: {}, 完成: {}, 失败: {}", batchId, completedCount, errorCount);
    }

    /**
     * 关闭调度器
     */
    @PreDestroy
    public void shutdown() {
        log.info("正在关闭批量任务进度管理器...");

        // 取消所有调度任务
        for (BatchTaskMetadata metadata : activeTasks.values()) {
            metadata.scheduledFuture().cancel(false);
        }
        activeTasks.clear();

        // 关闭调度器
        ExecutorShutdownUtil.gracefulShutdown(scheduler, "批量任务进度调度器");

        // 清空缓存
        progressCache.invalidateAll();

        log.info("批量任务进度管理器已关闭");
    }
}
