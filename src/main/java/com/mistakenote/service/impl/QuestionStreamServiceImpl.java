package com.mistakenote.service.impl;

import com.mistakenote.common.constant.SystemConstants;
import com.mistakenote.config.SimilarityProperties;
import com.mistakenote.entity.converter.QuestionConverter;
import com.mistakenote.entity.domain.QuestionDO;
import com.mistakenote.entity.enums.QuestionTypeEnum;
import com.mistakenote.entity.model.QuestionModel;
import com.mistakenote.entity.model.QuestionTagModel;
import com.mistakenote.entity.param.SearchSimilarParam;
import com.mistakenote.entity.vo.QuestionDetailVO;
import com.mistakenote.entity.vo.UploadProgressEvent;
import com.mistakenote.exception.BusinessException;
import com.mistakenote.infrastructure.ai.AiServiceClient;
import com.mistakenote.infrastructure.ocr.OcrService;
import com.mistakenote.infrastructure.rag.RagService;
import com.mistakenote.infrastructure.storage.StorageService;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.mapper.QuestionMapper;
import com.mistakenote.service.QuestionStreamService;
import com.mistakenote.service.tx.QuestionTxService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 错题流式处理服务实现
 * <p>
 * 使用 SSE 实时推送处理进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
public class QuestionStreamServiceImpl implements QuestionStreamService {

    @Resource
    private SimilarityProperties similarityProperties;

    @Resource
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    @Resource
    private QuestionConverter converter;

    @Resource
    private StorageService storageService;

    @Resource
    private AiServiceClient aiService;

    @Resource
    private RagService ragService;

    @Resource
    private OcrService ocrService;

    @Resource
    private QuestionTxService questionTxService;

    /**
     * 创建 SSE Emitter 并开始流式处理图片
     * <p>
     * 包含文件校验、Emitter 创建、异步任务执行等完整流程
     *
     * @param image       图片文件
     * @param answer      正确答案（可选）
     * @param analysis    解析（可选）
     * @param wrongAnswer 错误答案（可选）
     * @return SSE 发射器
     * @throws IOException IO 异常
     */
    @Override
    public SseEmitter createStreamingEmitter(MultipartFile image,
                                             String answer, String analysis, String wrongAnswer) throws IOException {
        // 校验文件不能为空
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("图片文件不能为空");
        }

        // 校验文件大小（最大10MB）
        if (image.getSize() > SystemConstants.MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("图片文件大小不能超过10MB");
        }

        // 校验文件类型
        String contentType = image.getContentType();
        if (contentType == null || !SystemConstants.ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("仅支持 JPG、PNG、GIF 格式的图片");
        }

        // 校验文件名长度和安全性
        String originalFilename = image.getOriginalFilename();
        if (originalFilename != null) {
            if (originalFilename.length() > SystemConstants.MAX_FILENAME_LENGTH) {
                throw new IllegalArgumentException("文件名过长");
            }
            // 检查文件名是否包含路径遍历字符
            if (originalFilename.contains("..") || originalFilename.contains("/") || originalFilename.contains("\\")) {
                throw new IllegalArgumentException("非法文件名");
            }
        }

        // 创建 SSE Emitter，超时设置为 5 分钟
        SseEmitter emitter = new SseEmitter(SystemConstants.SSE_TIMEOUT_MS);

        // 添加超时和完成回调
        emitter.onTimeout(() -> {
            log.warn("SSE 连接超时");
            emitter.complete();
        });
        emitter.onCompletion(() -> log.info("SSE 连接完成"));
        emitter.onError((e) -> log.error("SSE 连接错误", e));

        // 异步执行处理（使用 CompletableFuture 而非手动创建线程）
        byte[] imageBytes = image.getBytes();
        String filename = image.getOriginalFilename();

        // 使用 CompletableFuture 异步执行，使用自定义线程池避免阻塞 ForkJoinPool
        CompletableFuture.runAsync(() -> {
            try {
                createFromImageStreaming(
                        imageBytes, filename, answer, analysis, wrongAnswer, emitter);
            } catch (Exception e) {
                log.error("流式处理失败", e);
                emitter.completeWithError(e);
            }
        }, taskExecutor);

        // 立即发送第一个事件，确认连接建立
        try {
            emitter.send(SseEmitter.event()
                    .name("connect")
                    .data("{\"stage\":\"PREPARING\",\"progress\":0,\"message\":\"连接已建立\"}"));
        } catch (Exception e) {
            log.warn("发送初始事件失败", e);
        }

        return emitter;
    }

    /**
     * 图片识别并录入错题（流式进度版）
     * <p>
     * 处理流程（8个阶段）：
     * 1. PREPARING - 初始化处理流程
     * 2. UPLOADING - 接收图片数据
     * 3. OCR - OCR识别题目内容
     * 4. SIMILARITY_CHECK - 相似题目检测（向量检索 + AI比对）
     * 5. TAGGING - AI标签识别（学科、难度、知识点）
     * 6. STORING - 保存图片到存储
     * 7. SAVING - 保存题目数据和错误记录
     * 8. INDEXING - 建立向量索引
     * <p>
     * 如果检测到重复题目，直接返回已存在的题目详情
     *
     * @param imageBytes  图片二进制数据
     * @param filename    原始文件名
     * @param answer      正确答案（可选）
     * @param analysis    解析（可选）
     * @param wrongAnswer 错误答案（可选）
     * @param emitter     SSE发射器，用于推送进度事件
     */
    @Override
    public void createFromImageStreaming(byte[] imageBytes, String filename,
                                         String answer, String analysis, String wrongAnswer,
                                         SseEmitter emitter) {
        long startTime = System.currentTimeMillis();
        String imagePath = null;
        AtomicBoolean completed = new AtomicBoolean(false);

        try {
            // 阶段 1: 准备
            sendStage(emitter, UploadProgressEvent.Stage.PREPARING, 50, "正在初始化处理流程...");

            // 阶段 2: 接收图片
            sendStage(emitter, UploadProgressEvent.Stage.UPLOADING, 30, "正在接收图片数据...");
            sendStage(emitter, UploadProgressEvent.Stage.UPLOADING, 80, "图片接收完成，准备识别...");

            // 阶段 3: OCR 识别
            sendStage(emitter, UploadProgressEvent.Stage.OCR, 10, "AI正在识别图片内容...");
            long ocrStart = System.currentTimeMillis();

            OcrService.OcrResult ocrResult = ocrService.recognizeQuestion(imageBytes);

            if (!ocrResult.success()) {
                throw new BusinessException("OCR识别失败，请检查图片清晰度后重试");
            }

            String text = ocrResult.text();
            log.info("OCR识别完成，耗时{}ms, 内容: {}",
                    System.currentTimeMillis() - ocrStart,
                    text.substring(0, Math.min(50, text.length())));

            sendStage(emitter, UploadProgressEvent.Stage.OCR, 70,
                    String.format("识别成功，检测到 %d 个字符", text.length()));

            // 阶段 4: 相似题目检测
            sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 20,
                    "正在搜索相似题目...");

            String duplicateId = checkDuplicateStreaming(text, emitter);

            if (duplicateId != null) {
                // 是重复题目，直接返回已存在的题目
                sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 100,
                        "检测到重复题目，直接返回");

                QuestionDetailVO existing = getQuestionDetail(duplicateId);
                existing.setAnalysis("【重复题目】此题已在错题本中存在，已添加新的错误记录");

                // 记录新的错误（事务性操作）
                questionTxService.recordErrorForExistingTransactional(duplicateId, text, wrongAnswer);

                sendStage(emitter, UploadProgressEvent.Stage.SAVING, 100, "记录错误完成");
                sendStage(emitter, UploadProgressEvent.Stage.COMPLETED, 100,
                        "处理完成！该题已存在，已添加新错误记录");

                emitter.send(UploadProgressEvent.completed(existing));
                completed.set(true);
                return;
            }

            sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 100,
                    "未检测到重复，继续处理...");

            // 阶段 5: AI 标签识别
            sendStage(emitter, UploadProgressEvent.Stage.TAGGING, 20,
                    "AI正在分析题目知识点...");

            QuestionTagModel tags = aiService.autoTag(text);

            sendStage(emitter, UploadProgressEvent.Stage.TAGGING, 80,
                    String.format("识别完成：%s · %s · 知识点：%s",
                            tags.getSubject(),
                            tags.getDifficulty(),
                            String.join("、", tags.getTags())));

            // 阶段 6: 保存图片
            sendStage(emitter, UploadProgressEvent.Stage.STORING, 50, "正在保存图片...");
            imagePath = storageService.store(imageBytes, filename);
            sendStage(emitter, UploadProgressEvent.Stage.STORING, 100, "图片保存完成");

            // 阶段 7 & 8: 事务性保存数据和建立索引
            sendStage(emitter, UploadProgressEvent.Stage.SAVING, 30, "正在保存题目数据...");

            QuestionModel questionModel = buildQuestion(text, imagePath, answer, analysis, tags);
            QuestionDetailVO result = questionTxService.saveQuestionTransactional(questionModel, wrongAnswer, tags.getError_type());

            sendStage(emitter, UploadProgressEvent.Stage.SAVING, 100, "数据保存完成");
            sendStage(emitter, UploadProgressEvent.Stage.INDEXING, 100, "索引建立完成");

            // 完成
            long totalTime = System.currentTimeMillis() - startTime;

            sendStage(emitter, UploadProgressEvent.Stage.COMPLETED, 100,
                    String.format("处理完成！总耗时 %.1f 秒", totalTime / 1000.0));

            emitter.send(UploadProgressEvent.completed(result));
            completed.set(true);

            log.info("流式图片处理完成，总耗时{}ms", totalTime);

        } catch (Exception e) {
            log.error("流式图片处理失败", e);
            // 清理已保存的图片
            if (imagePath != null) {
                try {
                    storageService.delete(imagePath);
                    log.info("已清理失败的图片: {}", imagePath);
                } catch (Exception cleanupEx) {
                    log.warn("清理图片失败: {}", imagePath, cleanupEx);
                }
            }
            try {
                emitter.send(UploadProgressEvent.error("处理失败，请稍后重试"));
            } catch (Exception ex) {
                log.error("发送错误事件失败", ex);
            }
        } finally {
            // 确保 emitter 一定被关闭（使用原子布尔保证线程安全）
            if (!completed.get()) {
                try {
                    emitter.completeWithError(new RuntimeException("处理未完成"));
                } catch (Exception e) {
                    log.debug("Emitter 关闭失败", e);
                }
            } else {
                try {
                    emitter.complete();
                } catch (Exception e) {
                    log.debug("Emitter 关闭失败", e);
                }
            }
        }
    }


    /**
     * 流式相似题目检测，带进度推送
     * <p>
     * 检查所有相似度达标的候选题目，而不仅仅是第一个
     */
    private String checkDuplicateStreaming(String text, SseEmitter emitter) {
        try {
            sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 30,
                    "正在检索向量数据库...");

            SearchSimilarParam param = new SearchSimilarParam();
            param.setQuery(text);
            param.setTopK(5);
            param.setSimilarityThreshold(similarityProperties.getThresholdDefault());

            List<RagService.SimilarQuestion> candidates = ragService.searchSimilar(param);

            if (candidates == null || candidates.isEmpty()) {
                sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 60,
                        "未找到相似题目");
                return null;
            }

            sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 50,
                    String.format("找到 %d 个候选题目，正在AI比对...", candidates.size()));

            // 筛选出相似度 >= thresholdHigh 的候选
            List<RagService.SimilarQuestion> highSimilarityCandidates = candidates.stream()
                    .filter(c -> c.similarityScore() >= similarityProperties.getThresholdHigh())
                    .toList();

            if (highSimilarityCandidates.isEmpty()) {
                sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 70,
                        "相似度不够高，视为新题目");
                return null;
            }

            // 检查所有高相似度候选
            for (int i = 0; i < highSimilarityCandidates.size(); i++) {
                RagService.SimilarQuestion candidate = highSimilarityCandidates.get(i);
                int progress = 80 + (i * 15 / highSimilarityCandidates.size());

                sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, progress,
                        String.format("正在深度比对第 %d/%d 个候选 (相似度 %.1f%%)...",
                                i + 1, highSimilarityCandidates.size(), candidate.similarityScore() * 100));

                try {
                    AiServiceClient.QuestionComparisonResult comparison =
                            aiService.compareQuestions(text, candidate.questionText());

                    if (comparison.isSameQuestion() && comparison.confidence() >= similarityProperties.getComparisonConfidence()) {
                        sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 95,
                                String.format("确认重复！置信度 %.0f%%", comparison.confidence() * 100));
                        return candidate.questionId();
                    }
                } catch (Exception e) {
                    log.warn("比对候选题目 {} 失败", candidate.questionId(), e);
                    // 继续检查下一个候选
                }
            }

            sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 90,
                    "未找到重复题目");
            return null;

        } catch (Exception e) {
            log.error("相似题目检测失败", e);
            sendStage(emitter, UploadProgressEvent.Stage.SIMILARITY_CHECK, 100,
                    "检测过程出错，继续处理...");
            return null;
        }
    }

    /**
     * 构建错题对象
     *
     * @param text       题目文本
     * @param imagePath  图片存储路径
     * @param answer     正确答案
     * @param analysis   解析
     * @param tags       AI识别的标签（学科、难度、知识点等）
     * @return 构建好的错题对象
     */
    private QuestionModel buildQuestion(String text, String imagePath,
                                        String answer, String analysis, QuestionTagModel tags) {
        QuestionModel questionModel = new QuestionModel();
        questionModel.setQuestionText(text);
        questionModel.setQuestionImage(imagePath);
        questionModel.setAnswer(answer);
        questionModel.setAnalysis(analysis);
        questionModel.setSource("图片录入");
        questionModel.setKnowledgePoints(tags.getTags());
        questionModel.setSubject(tags.getSubject());
        questionModel.setDifficulty(tags.getDifficulty());
        // 安全地转换题目类型，非法值时默认为null
        if (tags.getQuestion_type() != null && !tags.getQuestion_type().isEmpty()) {
            try {
                questionModel.setType(QuestionTypeEnum.valueOf(tags.getQuestion_type()));
            } catch (IllegalArgumentException e) {
                log.warn("AI返回无效的题目类型: {}", tags.getQuestion_type());
                questionModel.setType(null);
            }
        }
        return questionModel;
    }

    /**
     * 获取错题详情（简化版，不包含错误记录）
     *
     * @param id 错题唯一标识
     * @return 错题详情VO
     * @throws RuntimeException 题目不存在时抛出
     */
    private QuestionDetailVO getQuestionDetail(String id) {
        QuestionDO entity = questionMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException("题目不存在");
        }
        return converter.toDetailVO(converter.toDomain(entity, List.of()));
    }

}
