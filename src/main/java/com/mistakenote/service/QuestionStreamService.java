package com.mistakenote.service;

import com.mistakenote.entity.vo.UploadProgressEvent;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * 错题流式处理服务
 * <p>
 * 提供 SSE 流式响应的图片上传处理功能，实时推送处理进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface QuestionStreamService {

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
    SseEmitter createStreamingEmitter(MultipartFile image,
                                      String answer, String analysis, String wrongAnswer) throws IOException;

    /**
     * 从图片流式创建错题
     * <p>
     * 处理流程：
     * 1. 接收图片 (UPLOADING)
     * 2. OCR 识别 (OCR)
     * 3. 相似题目检测 (SIMILARITY_CHECK)
     * 4. AI 标签识别 (TAGGING)
     * 5. 图片存储 (STORING)
     * 6. 数据入库 (SAVING)
     * 7. 建立索引 (INDEXING)
     * 8. 完成 (COMPLETED)
     *
     * @param imageBytes   图片字节数组
     * @param filename     原始文件名
     * @param answer       正确答案（可选）
     * @param analysis     解析（可选）
     * @param wrongAnswer  错误答案（可选）
     * @param emitter      SSE 发射器，用于推送进度
     */
    void createFromImageStreaming(byte[] imageBytes, String filename,
                                  String answer, String analysis, String wrongAnswer,
                                  SseEmitter emitter);

    /**
     * 发送进度事件
     *
     * @param emitter SSE 发射器
     * @param event   进度事件
     */
    default void sendProgress(SseEmitter emitter, UploadProgressEvent event) {
        try {
            // 使用 SseEmitter.event() 构建标准 SSE 事件，确保格式正确
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(event));
        } catch (Exception e) {
            // 客户端可能已断开，忽略发送失败
        }
    }

    /**
     * 发送阶段进度
     *
     * @param emitter       SSE 发射器
     * @param stage         当前阶段
     * @param stageProgress 阶段内进度 0-100
     * @param message       提示信息
     */
    default void sendStage(SseEmitter emitter, UploadProgressEvent.Stage stage,
                           int stageProgress, String message) {
        sendProgress(emitter, UploadProgressEvent.of(stage, stageProgress, message));
    }
}
