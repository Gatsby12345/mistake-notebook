package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图片上传处理进度事件
 * <p>
 * 用于 SSE 流式响应，实时通知前端处理进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadProgressEvent {

    /**
     * 处理阶段
     */
    private Stage stage;

    /**
     * 整体进度百分比 (0-100)
     */
    private int progress;

    /**
     * 阶段内进度百分比 (0-100)
     */
    private int stageProgress;

    /**
     * 提示信息
     */
    private String message;

    /**
     * 当前阶段耗时（毫秒）
     */
    private Long durationMs;

    /**
     * 结果数据（仅在 COMPLETED 阶段有值）
     */
    private QuestionDetailVO result;

    /**
     * 错误信息（仅在 ERROR 阶段有值）
     */
    private String error;

    /**
     * 处理阶段枚举
     */
    public enum Stage {
        /**
         * 准备中
         */
        PREPARING("准备中", "正在初始化...", 0, 5),

        /**
         * 上传接收中
         */
        UPLOADING("接收图片", "正在接收图片数据...", 5, 10),

        /**
         * OCR 识别中
         */
        OCR("OCR识别", "AI正在识别题目内容...", 10, 35),

        /**
         * 相似题目检测
         */
        SIMILARITY_CHECK("查重检测", "正在检测相似题目...", 35, 55),

        /**
         * AI 标签识别
         */
        TAGGING("智能标注", "AI正在分析知识点...", 55, 75),

        /**
         * 图片存储
         */
        STORING("保存图片", "正在保存图片...", 75, 80),

        /**
         * 数据入库
         */
        SAVING("数据入库", "正在保存到数据库...", 80, 90),

        /**
         * 建立索引
         */
        INDEXING("建立索引", "正在建立搜索索引...", 90, 95),

        /**
         * 完成
         */
        COMPLETED("完成", "处理完成！", 95, 100),

        /**
         * 错误
         */
        ERROR("错误", "处理出错", 0, 0);

        private final String displayName;
        private final String defaultMessage;
        private final int progressStart;
        private final int progressEnd;

        Stage(String displayName, String defaultMessage, int progressStart, int progressEnd) {
            this.displayName = displayName;
            this.defaultMessage = defaultMessage;
            this.progressStart = progressStart;
            this.progressEnd = progressEnd;
        }

        /**
         * 计算该阶段的整体进度
         *
         * @param stageProgress 阶段内进度 0-100
         * @return 整体进度 0-100
         */
        public int calculateProgress(int stageProgress) {
            if (this == ERROR) return 0;
            if (this == COMPLETED) return 100;
            return progressStart + (progressEnd - progressStart) * stageProgress / 100;
        }
    }

    /**
     * 创建阶段事件
     */
    public static UploadProgressEvent of(Stage stage, int stageProgress, String message) {
        return UploadProgressEvent.builder()
                .stage(stage)
                .progress(stage.calculateProgress(stageProgress))
                .stageProgress(stageProgress)
                .message(message != null ? message : stage.defaultMessage)
                .build();
    }

    /**
     * 创建阶段事件（使用默认消息）
     */
    public static UploadProgressEvent of(Stage stage, int stageProgress) {
        return of(stage, stageProgress, null);
    }

    /**
     * 创建完成事件
     */
    public static UploadProgressEvent completed(QuestionDetailVO result) {
        return UploadProgressEvent.builder()
                .stage(Stage.COMPLETED)
                .progress(100)
                .stageProgress(100)
                .message("处理完成！")
                .result(result)
                .build();
    }

    /**
     * 创建错误事件
     */
    public static UploadProgressEvent error(String error) {
        return UploadProgressEvent.builder()
                .stage(Stage.ERROR)
                .progress(0)
                .stageProgress(0)
                .message("处理失败")
                .error(error)
                .build();
    }
}
