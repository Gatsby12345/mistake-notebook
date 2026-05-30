package com.mistakenote.service;

import com.mistakenote.common.ExecutorShutdownUtil;
import com.mistakenote.common.constant.SystemConstants;
import com.mistakenote.entity.vo.VariationProgressEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.*;

/**
 * 变式题生成进度通知器
 * <p>
 * 管理 SSE 连接，向订阅者推送生成进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Component
public class VariationProgressNotifier {

    /**
     * 存储活跃的 SSE 发射器
     * key: 任务ID, value: SseEmitter
     */
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /**
     * 待发送的事件缓存
     * key: 任务ID, value: 最新事件
     */
    private final Map<String, VariationProgressEvent> pendingEvents = new ConcurrentHashMap<>();

    /**
     * 下次可发送时间
     * key: 任务ID, value: 时间戳
     */
    private final Map<String, Long> nextSendTimes = new ConcurrentHashMap<>();

    /**
     * 已调度的任务
     * key: 任务ID, value: ScheduledFuture
     */
    private final Map<String, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    /**
     * 调度器
     */
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(2);

    /**
     * 注册 SSE 连接
     *
     * @param taskId 任务ID
     * @return SSE 发射器
     */
    public SseEmitter register(String taskId) {
        // 如果已存在，先移除旧的
        remove(taskId);

        // 创建新的发射器（无超时）
        SseEmitter emitter = new SseEmitter(0L);
        emitters.put(taskId, emitter);

        // 注册完成回调
        emitter.onCompletion(() -> {
            log.debug("SSE 连接完成: {}", taskId);
            emitters.remove(taskId);
        });

        // 注册超时回调
        emitter.onTimeout(() -> {
            log.warn("SSE 连接超时: {}", taskId);
            emitters.remove(taskId);
        });

        // 注册错误回调
        emitter.onError((e) -> {
            log.error("SSE 连接错误: {}", taskId, e);
            emitters.remove(taskId);
        });

        log.info("SSE 连接已注册: {}", taskId);
        return emitter;
    }

    /**
     * 移除 SSE 连接
     *
     * @param taskId 任务ID
     */
    public void remove(String taskId) {
        SseEmitter emitter = emitters.remove(taskId);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception e) {
                log.debug("关闭旧 SSE 连接时出错: {}", taskId);
            }
        }
    }

    /**
     * 发送进度事件（带节流）
     * <p>
     * 同一任务的事件最多每 200ms 发送一次，中间产生的事件会被合并
     *
     * @param taskId 任务ID
     * @param event  进度事件
     */
    public void notify(String taskId, VariationProgressEvent event) {
        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            log.debug("无活跃的 SSE 连接: {}", taskId);
            return;
        }

        long now = System.currentTimeMillis();
        Long nextSendTime = nextSendTimes.get(taskId);

        // 缓存最新事件
        pendingEvents.put(taskId, event);

        if (nextSendTime == null || now >= nextSendTime) {
            // 可以立即发送
            sendPendingNow(taskId);
            nextSendTimes.put(taskId, now + SystemConstants.SSE_THROTTLE_MS);
        } else {
            // 需要延迟发送，如果还没调度则创建调度
            scheduleSend(taskId, nextSendTime - now);
        }
    }

    /**
     * 立即发送待处理的事件
     *
     * @param taskId 任务ID
     */
    private void sendPendingNow(String taskId) {
        VariationProgressEvent event = pendingEvents.remove(taskId);
        if (event == null) {
            return;
        }

        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            return;
        }

        try {
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(event));
            log.debug("进度事件已发送 [{}]: {}%", taskId, event.getProgress());
        } catch (Exception e) {
            log.warn("发送进度事件失败 [{}]: {}", taskId, e.getMessage());
            emitters.remove(taskId);
            pendingEvents.remove(taskId);
        }
    }

    /**
     * 调度延迟发送
     *
     * @param taskId 任务ID
     * @param delay  延迟毫秒
     */
    private void scheduleSend(String taskId, long delay) {
        if (scheduledTasks.containsKey(taskId)) {
            return; // 已有调度，跳过
        }

        ScheduledFuture<?> future = executor.schedule(() -> {
            try {
                sendPendingNow(taskId);
                scheduledTasks.remove(taskId);
                nextSendTimes.put(taskId, System.currentTimeMillis() + SystemConstants.SSE_THROTTLE_MS);
            } catch (Exception e) {
                log.warn("延迟发送失败 [{}]: {}", taskId, e.getMessage());
            }
        }, delay, TimeUnit.MILLISECONDS);

        scheduledTasks.put(taskId, future);
    }

    /**
     * 发送完成事件并关闭连接
     * <p>
     * 立即发送，不受节流限制
     *
     * @param taskId 任务ID
     * @param event  完成事件
     */
    public void notifyComplete(String taskId, VariationProgressEvent event) {
        // 取消任何待处理的调度
        cancelScheduled(taskId);

        // 移除待发送事件
        pendingEvents.remove(taskId);

        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            return;
        }

        try {
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(event));
            emitter.complete();
            log.debug("完成事件已发送 [{}]", taskId);
        } catch (Exception e) {
            log.warn("发送完成事件失败 [{}]: {}", taskId, e.getMessage());
        } finally {
            emitters.remove(taskId);
            nextSendTimes.remove(taskId);
        }
    }

    /**
     * 发送错误事件并关闭连接
     * <p>
     * 立即发送，不受节流限制
     *
     * @param taskId 任务ID
     * @param error  错误信息
     */
    public void notifyError(String taskId, String error) {
        // 取消任何待处理的调度
        cancelScheduled(taskId);

        // 移除待发送事件
        pendingEvents.remove(taskId);

        SseEmitter emitter = emitters.get(taskId);
        if (emitter == null) {
            return;
        }

        try {
            VariationProgressEvent event = VariationProgressEvent.failed(error);
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(event));
            emitter.complete();
            log.debug("错误事件已发送 [{}]", taskId);
        } catch (Exception e) {
            log.warn("发送错误事件失败 [{}]: {}", taskId, e.getMessage());
        } finally {
            emitters.remove(taskId);
            nextSendTimes.remove(taskId);
        }
    }

    /**
     * 取消已调度的任务
     *
     * @param taskId 任务ID
     */
    private void cancelScheduled(String taskId) {
        ScheduledFuture<?> future = scheduledTasks.remove(taskId);
        if (future != null) {
            future.cancel(false);
        }
    }

    /**
     * 关闭调度器
     */
    @PreDestroy
    public void shutdown() {
        ExecutorShutdownUtil.gracefulShutdown(executor, "SSE 进度通知器");
    }
}
