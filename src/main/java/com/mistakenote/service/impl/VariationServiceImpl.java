package com.mistakenote.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mistakenote.common.BatchQueryUtil;
import com.mistakenote.common.ExecutorShutdownUtil;
import com.mistakenote.common.JsonUtils;
import com.mistakenote.common.PageUtils;
import com.mistakenote.entity.converter.VariationConverter;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.domain.VariationDO;
import com.mistakenote.entity.domain.VariationTaskDO;
import com.mistakenote.entity.enums.VariationTaskStatusEnum;
import com.mistakenote.entity.param.GenerateVariationRequest;
import com.mistakenote.entity.param.VariationListRequest;
import com.mistakenote.entity.vo.*;
import com.mistakenote.exception.BusinessException;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.VariationMapper;
import com.mistakenote.mapper.VariationTaskMapper;
import com.mistakenote.service.BatchProgressManager;
import com.mistakenote.service.VariationGenerationService;
import com.mistakenote.service.VariationProgressNotifier;
import com.mistakenote.service.VariationService;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 变式题服务实现
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class VariationServiceImpl implements VariationService {

    /**
     * 共享调度器（单线程处理所有批量任务 SSE 轮询，避免每个连接创建线程池）
     */
    private final ScheduledExecutorService sseScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "variation-sse-scheduler");
        t.setDaemon(true);
        return t;
    });

    @Resource
    private VariationTaskMapper taskMapper;

    @Resource
    private VariationMapper variationMapper;

    @Resource
    private VariationGenerationService generationService;

    @Resource
    private VariationProgressNotifier progressNotifier;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private BatchProgressManager batchProgressManager;

    @Resource
    private VariationConverter variationConverter;

    @Override
    @Transactional
    public VariationTaskVO submitGenerationTask(GenerateVariationRequest request) {
        String questionId = request.getQuestionId();
        int count = request.getCount();

        log.info("提交变式题生成任务: questionId={}, count={}", questionId, count);

        // 1. 幂等检查：是否存在进行中的任务
        VariationTaskDO runningTask = taskMapper.selectRunningTaskByQuestionId(questionId);
        if (runningTask != null) {
            log.info("存在进行中的任务，返回现有任务: taskId={}", runningTask.getId());
            return variationConverter.toTaskVO(runningTask);
        }

        // 2. 创建新任务
        String taskId = UUID.randomUUID().toString();
        VariationTaskDO task = new VariationTaskDO();
        task.setId(taskId);
        task.setQuestionId(questionId);
        task.setCount(count);
        task.setStatus(VariationTaskStatusEnum.PENDING.getCode());
        task.setProgress(0);
        task.setCurrentStage(VariationTaskStatusEnum.PENDING.getCode());
        task.setMessage("任务已提交，等待执行...");
        task.setResultCount(0);
        task.setCreatedAt(LocalDateTime.now());
        task.setStartedAt(null);
        task.setCompletedAt(null);

        taskMapper.insert(task);

        log.info("新任务已创建: taskId={}", taskId);

        // 3. 提交异步执行
        generationService.executeGeneration(taskId, questionId, count);

        return variationConverter.toTaskVO(task);
    }

    @Override
    public SseEmitter subscribeProgress(String taskId) {
        log.info("订阅任务进度: taskId={}", taskId);

        // 检查任务是否存在
        VariationTaskDO task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在: " + taskId);
        }

        // 如果任务已完成或失败，直接推送结果后关闭
        if (VariationTaskStatusEnum.COMPLETED.getCode().equals(task.getStatus())
                || VariationTaskStatusEnum.FAILED.getCode().equals(task.getStatus())) {
            SseEmitter emitter = new SseEmitter(0L);
            try {
                if (VariationTaskStatusEnum.COMPLETED.getCode().equals(task.getStatus())) {
                    emitter.send(SseEmitter.event()
                            .name("progress")
                            .data(VariationProgressEvent.completed(task.getCount())));
                } else {
                    emitter.send(SseEmitter.event()
                            .name("progress")
                            .data(VariationProgressEvent.failed(task.getErrorMsg())));
                }
                emitter.complete();
            } catch (Exception e) {
                log.error("发送完成状态失败", e);
            }
            return emitter;
        }

        // 注册 SSE 连接
        SseEmitter emitter = progressNotifier.register(taskId);

        // 立即发送当前任务状态，让前端知道连接已建立
        try {
            VariationProgressEvent.Stage stage =
                    VariationProgressEvent.Stage.valueOf(task.getStatus());
            VariationProgressEvent event =
                    VariationProgressEvent.builder()
                            .stage(stage)
                            .progress(task.getProgress())
                            .message(task.getMessage())
                            .currentItem(task.getResultCount())
                            .totalItems(task.getCount())
                            .build();
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(event));
            log.debug("已发送初始状态: taskId={}, status={}", taskId, task.getStatus());
        } catch (Exception e) {
            log.warn("发送初始状态失败: {}", e.getMessage());
        }

        return emitter;
    }

    @Override
    public VariationTaskVO getTaskStatus(String taskId) {
        VariationTaskDO task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在: " + taskId);
        }
        return variationConverter.toTaskVO(task);
    }

    @Override
    public List<VariationVO> listVariations(VariationListRequest request) {
        List<VariationDO> entities;

        if (request.getTaskId() != null && !request.getTaskId().isEmpty()) {
            entities = variationMapper.selectByTaskId(request.getTaskId());
        } else if (request.getQuestionId() != null && !request.getQuestionId().isEmpty()) {
            entities = variationMapper.selectByQuestionId(request.getQuestionId());
        } else {
            return new ArrayList<>();
        }

        return variationConverter.toVOList(entities);
    }

    @Override
    public List<VariationVO> getLatestVariations(String questionId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 5;
        }
        List<VariationDO> entities = variationMapper.selectLatestByQuestionId(questionId, limit);
        return variationConverter.toVOList(entities);
    }

    @Override
    public VariationTaskVO getRunningTaskByQuestionId(String questionId) {
        VariationTaskDO task = taskMapper.selectRunningTaskByQuestionId(questionId);
        if (task == null) {
            return null;
        }
        // 只返回正在运行或待处理的任务
        if (VariationTaskStatusEnum.RUNNING.getCode().equals(task.getStatus())
                || VariationTaskStatusEnum.PENDING.getCode().equals(task.getStatus())) {
            return variationConverter.toTaskVO(task);
        }
        return null;
    }

    @Override
    @Transactional
    public String submitBatchGenerationTask(List<String> questionIds, int countPerQuestion) {
        String batchId = UUID.randomUUID().toString();
        log.info("提交批量变式题生成任务: batchId={}, questionCount={}, countPerQuestion={}",
                batchId, questionIds.size(), countPerQuestion);

        int actualTaskCount = 0;

        // 为每个错题创建子任务
        for (String questionId : questionIds) {
            // 检查是否已有进行中的任务
            VariationTaskDO runningTask = taskMapper.selectRunningTaskByQuestionId(questionId);
            if (runningTask != null) {
                log.info("错题 {} 已有进行中的任务，跳过", questionId);
                continue;
            }

            String taskId = UUID.randomUUID().toString();
            VariationTaskDO task = new VariationTaskDO();
            task.setId(taskId);
            task.setQuestionId(questionId);
            task.setBatchId(batchId);
            task.setCount(countPerQuestion);
            task.setStatus(VariationTaskStatusEnum.PENDING.getCode());
            task.setProgress(0);
            task.setCurrentStage(VariationTaskStatusEnum.PENDING.getCode());
            task.setMessage("等待执行...");
            task.setResultCount(0);
            task.setCreatedAt(LocalDateTime.now());

            taskMapper.insert(task);
            actualTaskCount++;

            // 提交异步执行
            generationService.executeGeneration(taskId, questionId, countPerQuestion);
        }

        // 注册批量任务进度跟踪（只有实际创建的任务才计入）
        if (actualTaskCount > 0) {
            batchProgressManager.registerBatch(batchId, actualTaskCount);
        }

        return batchId;
    }

    @Override
    public SseEmitter subscribeBatchProgress(String batchId) {
        log.info("订阅批量任务进度: batchId={}", batchId);

        SseEmitter emitter = new SseEmitter(0L);

        // 1. 检查缓存中是否有进度
        BatchVariationProgressEvent cachedProgress =
                batchProgressManager.getProgress(batchId);

        if (cachedProgress != null) {
            // 如果任务已完成或失败，直接返回结果
            if (cachedProgress.getStage() == BatchVariationProgressEvent.Stage.COMPLETED
                    || cachedProgress.getStage() == BatchVariationProgressEvent.Stage.FAILED) {
                try {
                    emitter.send(SseEmitter.event().name("progress").data(cachedProgress));
                    emitter.complete();
                    log.debug("批量任务已结束，直接返回结果: batchId={}", batchId);
                } catch (Exception e) {
                    log.warn("发送完成事件失败: batchId={}", batchId, e);
                }
                return emitter;
            }

            // 发送当前进度
            try {
                emitter.send(SseEmitter.event().name("progress").data(cachedProgress));
            } catch (Exception e) {
                log.warn("发送初始进度失败: batchId={}", batchId, e);
                emitter.completeWithError(e);
                return emitter;
            }
        }

        // 2. 启动轻量级轮询（使用共享调度器，避免资源泄漏）
        ScheduledFuture<?> future = sseScheduler.scheduleAtFixedRate(() -> {
            try {
                BatchVariationProgressEvent progress =
                        batchProgressManager.getProgress(batchId);

                if (progress == null) {
                    // 缓存中没有，可能是新任务，等待下次轮询
                    return;
                }

                // 发送进度更新
                emitter.send(SseEmitter.event().name("progress").data(progress));

                // 检查是否完成
                if (progress.getStage() == BatchVariationProgressEvent.Stage.COMPLETED
                        || progress.getStage() == BatchVariationProgressEvent.Stage.FAILED) {
                    emitter.complete();
                }
            } catch (Exception e) {
                log.warn("发送批量进度事件失败: batchId={}", batchId, e);
                try {
                    emitter.completeWithError(e);
                } catch (Exception ignored) {
                }
            }
        }, 500, 500, TimeUnit.MILLISECONDS);

        // 3. 注册清理回调（只取消 future，不关闭共享调度器）
        emitter.onCompletion(() -> {
            log.debug("SSE 连接完成: batchId={}", batchId);
            future.cancel(false);
        });
        emitter.onTimeout(() -> {
            log.warn("SSE 连接超时: batchId={}", batchId);
            future.cancel(false);
        });
        emitter.onError((e) -> {
            log.error("SSE 连接错误: batchId={}", batchId, e);
            future.cancel(false);
        });

        return emitter;
    }


    @Override
    public List<VariationHistoryVO> listVariationHistory(String subject, int page, int size) {
        PageUtils.Pagination pagination = PageUtils.Pagination.of(page, size);
        List<VariationDO> variations = variationMapper.selectPaged(subject, pagination.offset(), pagination.size());

        // 批量查询原题信息，避免 N+1 查询问题
        List<String> questionIds = BatchQueryUtil.extractIds(
                variations, VariationDO::getQuestionId);
        Map<String, QuestionDO> questionMap = BatchQueryUtil.toMap(
                questionIds, questionMapper::selectByIds, QuestionDO::getId);

        return variations.stream().map(v -> {
            VariationHistoryVO vo = new VariationHistoryVO();
            vo.setId(v.getId());
            vo.setTaskId(v.getTaskId());
            vo.setQuestionId(v.getQuestionId());
            vo.setVariationText(v.getVariationText());
            vo.setAnswer(v.getAnswer());
            vo.setDifficulty(v.getDifficulty());
            vo.setSequenceNum(v.getSequenceNum());
            vo.setCreatedAt(v.getCreatedAt());

            // 从缓存获取原题信息
            QuestionDO question = questionMap.get(v.getQuestionId());
            if (question != null) {
                vo.setOriginalQuestionText(question.getQuestionText());
                vo.setSubject(question.getSubject());
                // 将 JSON 字符串解析为 List<String>
                List<String> kpList = parseKnowledgePoints(question.getKnowledgePoints());
                vo.setKnowledgePoints(kpList);
            }

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public long countVariationHistory(String subject) {
        return variationMapper.countBySubject(subject);
    }

    /**
     * 解析知识点 JSON 字符串为 List
     *
     * @param knowledgePoints JSON 字符串，如 ["导数", "函数"]
     * @return List<String>，解析失败返回空列表
     */
    private List<String> parseKnowledgePoints(String knowledgePoints) {
        return JsonUtils.parseList(knowledgePoints, objectMapper);
    }

    /**
     * 关闭共享调度器
     */
    @PreDestroy
    public void shutdown() {
        ExecutorShutdownUtil.gracefulShutdown(sseScheduler, "变式题 SSE 调度器");
    }
}
