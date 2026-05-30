package com.mistakenote.service;

import com.mistakenote.entity.converter.VariationConverter;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.domain.VariationDO;
import com.mistakenote.entity.vo.BatchVariationProgressEvent;
import com.mistakenote.entity.vo.VariationProgressEvent;
import com.mistakenote.entity.vo.VariationVO;
import com.mistakenote.infrastructure.ai.AiServiceClient;
import com.mistakenote.infrastructure.ai.AiServiceClient.QuestionWithAnswer;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.mapper.VariationMapper;
import com.mistakenote.mapper.VariationTaskMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 变式题生成服务
 * <p>
 * 异步执行变式题生成任务，每生成一道推送一次进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class VariationGenerationService {

    @Resource
    private AiServiceClient aiService;

    @Resource
    private VariationTaskMapper taskMapper;

    @Resource
    private VariationMapper variationMapper;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private VariationProgressNotifier progressNotifier;

    @Resource
    private BatchProgressManager batchProgressManager;

    @Resource
    private VariationConverter variationConverter;

    /**
     * 异步执行变式题生成
     * <p>
     * 使用 @Async 在独立线程池中执行
     * 一次性调用 AI 生成所有变式题
     *
     * @param taskId     任务ID
     * @param questionId 原题ID
     * @param count      生成数量
     */
    @Async
    public void executeGeneration(String taskId, String questionId, int count) {
        log.info("开始执行变式题生成任务 [{}]: questionId={}, count={}", taskId, questionId, count);

        // 获取任务信息（用于批量进度更新）
        com.mistakenote.entity.domain.VariationTaskDO taskInfo = taskMapper.selectById(taskId);
        String batchId = taskInfo != null ? taskInfo.getBatchId() : null;

        try {
            // 1. 更新任务状态为运行中
            taskMapper.updateToRunning(taskId, "AI正在生成变式题...");

            // 2. 获取原题文本和学科
            QuestionDO question = questionMapper.selectById(questionId);
            if (question == null) {
                throw new RuntimeException("原题不存在: " + questionId);
            }

            String questionText = question.getQuestionText();
            if (questionText == null || questionText.trim().isEmpty()) {
                throw new RuntimeException("原题文本为空");
            }

            String subject = question.getSubject();

            // 3. 一次性调用 AI 生成所有变式题（包含答案）
            log.info("调用 AI 生成 {} 道变式题 [{}]，学科: {}", count, taskId, subject);
            List<QuestionWithAnswer> results = aiService.generateVariations(questionText, subject, count);

            if (results == null || results.isEmpty()) {
                throw new RuntimeException("AI 生成变式题失败，返回结果为空");
            }

            // 4. 批量保存变式题
            List<VariationDO> variations = new ArrayList<>();
            int generatedCount = Math.min(results.size(), count);

            for (int i = 0; i < generatedCount; i++) {
                QuestionWithAnswer qa = results.get(i);

                // 创建变式题实体
                VariationDO variation = new VariationDO();
                variation.setId(UUID.randomUUID().toString());
                variation.setTaskId(taskId);
                variation.setQuestionId(questionId);
                variation.setVariationText(qa.question());
                variation.setAnswer(qa.answer());
                variation.setDifficulty(Math.min(3 + i, 5)); // 难度递增，最高5
                variation.setSequenceNum(i + 1);
                variation.setCreatedAt(LocalDateTime.now());

                // 保存到数据库
                variationMapper.insert(variation);
                variations.add(variation);

                // 推送实时进度
                VariationVO vo = variationConverter.toVO(variation);
                sendProgressWithVariation(taskId, VariationProgressEvent.Stage.GENERATING,
                        (i + 1) * 100 / count, "已生成 " + (i + 1) + "/" + count + " 道变式题",
                        i + 1, count, vo);
            }

            // 5. 更新任务状态为完成
            int resultCount = variations.size();
            String completeMessage = String.format("成功生成 %d/%d 道变式题", resultCount, count);
            taskMapper.updateToCompleted(taskId, resultCount, completeMessage);

            // 6. 推送完成事件
            progressNotifier.notifyComplete(taskId,
                    VariationProgressEvent.completed(resultCount));

            // 7. 更新批量任务进度（如果是批量任务的一部分）
            if (batchId != null) {
                updateBatchProgress(batchId);
            }

            log.info("变式题生成任务完成 [{}]: 成功生成 {}/{} 道", taskId, resultCount, count);

        } catch (Exception e) {
            log.error("变式题生成任务失败 [{}]", taskId, e);

            // 更新任务状态为失败
            String errorMsg = e.getMessage();
            taskMapper.updateToFailed(taskId, errorMsg, "生成失败: " + errorMsg);

            // 推送失败事件
            progressNotifier.notifyError(taskId, errorMsg != null ? errorMsg : "生成失败");

            // 更新批量任务进度（如果是批量任务的一部分）
            if (batchId != null) {
                updateBatchProgress(batchId);
            }
        }
    }

    /**
     * 更新批量任务进度
     *
     * @param batchId 批量任务ID
     */
    private void updateBatchProgress(String batchId) {
        try {
            // 查询该批次的所有任务状态
            List<com.mistakenote.entity.domain.VariationTaskDO> tasks =
                    taskMapper.selectByBatchId(batchId);

            if (tasks.isEmpty()) {
                return;
            }

            int total = tasks.size();
            int completed = (int) tasks.stream()
                    .filter(t -> "COMPLETED".equals(t.getStatus())).count();
            int failed = (int) tasks.stream()
                    .filter(t -> "FAILED".equals(t.getStatus())).count();
            int running = (int) tasks.stream()
                    .filter(t -> "RUNNING".equals(t.getStatus()) || "PENDING".equals(t.getStatus())).count();

            int progress = (completed + failed) * 100 / total;

            BatchVariationProgressEvent event;
            if (running == 0) {
                // 全部完成
                event = BatchVariationProgressEvent.completed(total, completed, failed);
                batchProgressManager.markCompleted(batchId, completed, failed);
            } else {
                event = BatchVariationProgressEvent.of(
                        BatchVariationProgressEvent.Stage.RUNNING,
                        progress,
                        String.format("正在生成... (%d/%d 完成, %d 失败)", completed, total, failed),
                        completed + failed,
                        total,
                        completed,
                        failed
                );
                batchProgressManager.updateProgress(batchId, event);
            }

            log.debug("批量任务进度更新 [{}]: {}/{} 完成, {} 失败, {} 进行中",
                    batchId, completed, total, failed, running);
        } catch (Exception e) {
            log.warn("更新批量任务进度失败: batchId={}", batchId, e);
        }
    }

    /**
     * 发送进度事件（包含刚生成的变式题）
     */
    private void sendProgressWithVariation(String taskId, VariationProgressEvent.Stage stage,
                                            int progress, String message, int currentItem,
                                            int totalItems, VariationVO variation) {
        VariationProgressEvent event = VariationProgressEvent.builder()
                .stage(stage)
                .progress(progress)
                .message(message)
                .currentItem(currentItem)
                .totalItems(totalItems)
                .generatedVariation(variation)
                .build();
        progressNotifier.notify(taskId, event);
    }
}
