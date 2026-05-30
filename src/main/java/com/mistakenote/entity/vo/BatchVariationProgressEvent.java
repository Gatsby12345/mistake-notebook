package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 批量变式题生成进度事件
 * <p>
 * 用于 SSE 流式响应，实时通知前端批量生成进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchVariationProgressEvent {

    /**
     * 生成阶段
     */
    private Stage stage;

    /**
     * 整体进度百分比 (0-100)
     */
    private Integer progress;

    /**
     * 状态描述信息
     */
    private String message;

    /**
     * 当前正在处理的错题索引
     */
    private Integer currentItem;

    /**
     * 总共需要处理的错题数量
     */
    private Integer totalItems;

    /**
     * 已完成生成的变式题总数
     */
    private Integer completedCount;

    /**
     * 生成失败的错题数量
     */
    private Integer errorCount;

    /**
     * 当前正在处理的原题ID
     */
    private String currentQuestionId;

    /**
     * 当前任务的子进度事件（单题生成进度）
     */
    private VariationProgressEvent subProgress;

    /**
     * 错误信息（仅在 FAILED 阶段有值）
     */
    private String error;

    /**
     * 生成阶段枚举
     */
    public enum Stage {
        /**
         * 待处理
         */
        PENDING("待处理", "批量任务已提交，等待执行..."),

        /**
         * 运行中
         */
        RUNNING("运行中", "正在批量生成变式题..."),

        /**
         * 完成
         */
        COMPLETED("完成", "批量生成完成！"),

        /**
         * 失败
         */
        FAILED("失败", "批量生成失败");

        private final String displayName;
        private final String defaultMessage;

        Stage(String displayName, String defaultMessage) {
            this.displayName = displayName;
            this.defaultMessage = defaultMessage;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDefaultMessage() {
            return defaultMessage;
        }
    }

    /**
     * 创建进度事件
     */
    public static BatchVariationProgressEvent of(Stage stage, int progress, String message,
                                                  int currentItem, int totalItems,
                                                  int completedCount, int errorCount) {
        return BatchVariationProgressEvent.builder()
                .stage(stage)
                .progress(progress)
                .message(message != null ? message : stage.getDefaultMessage())
                .currentItem(currentItem)
                .totalItems(totalItems)
                .completedCount(completedCount)
                .errorCount(errorCount)
                .build();
    }

    /**
     * 创建完成事件
     */
    public static BatchVariationProgressEvent completed(int totalItems, int completedCount, int errorCount) {
        return BatchVariationProgressEvent.builder()
                .stage(Stage.COMPLETED)
                .progress(100)
                .message(Stage.COMPLETED.getDefaultMessage())
                .currentItem(totalItems)
                .totalItems(totalItems)
                .completedCount(completedCount)
                .errorCount(errorCount)
                .build();
    }

    /**
     * 创建失败事件
     */
    public static BatchVariationProgressEvent failed(String error) {
        return BatchVariationProgressEvent.builder()
                .stage(Stage.FAILED)
                .progress(0)
                .message(Stage.FAILED.getDefaultMessage())
                .errorCount(1)
                .error(error)
                .build();
    }
}
