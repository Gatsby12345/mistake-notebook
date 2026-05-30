package com.mistakenote.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 变式题生成进度事件
 * <p>
 * 用于 SSE 流式响应，实时通知前端生成进度
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariationProgressEvent {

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
     * 当前正在生成的题号（第几道）
     */
    private Integer currentItem;

    /**
     * 总共需要生成的数量
     */
    private Integer totalItems;

    /**
     * 已生成的变式题列表（每生成一道推送时包含）
     */
    private VariationVO generatedVariation;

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
        PENDING("待处理", "任务已提交，等待执行..."),

        /**
         * 排队等待执行
         */
        QUEUED("排队中", "任务已提交，等待执行..."),

        /**
         * 运行中
         */
        RUNNING("运行中", "任务正在执行..."),

        /**
         * AI生成中
         */
        GENERATING("生成中", "AI正在生成变式题..."),

        /**
         * 保存结果
         */
        STORING("保存中", "正在保存生成的变式题..."),

        /**
         * 完成
         */
        COMPLETED("完成", "变式题生成完成！"),

        /**
         * 失败
         */
        FAILED("失败", "生成失败");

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
    public static VariationProgressEvent of(Stage stage, int progress, String message,
                                             int currentItem, int totalItems) {
        return VariationProgressEvent.builder()
                .stage(stage)
                .progress(progress)
                .message(message != null ? message : stage.getDefaultMessage())
                .currentItem(currentItem)
                .totalItems(totalItems)
                .build();
    }

    /**
     * 创建进度事件（包含刚生成的变式题）
     */
    public static VariationProgressEvent of(Stage stage, int progress, String message,
                                             int currentItem, int totalItems,
                                             VariationVO generatedVariation) {
        VariationProgressEvent event = of(stage, progress, message, currentItem, totalItems);
        event.setGeneratedVariation(generatedVariation);
        return event;
    }

    /**
     * 创建完成事件
     */
    public static VariationProgressEvent completed(int totalItems) {
        return VariationProgressEvent.builder()
                .stage(Stage.COMPLETED)
                .progress(100)
                .message(Stage.COMPLETED.getDefaultMessage())
                .currentItem(totalItems)
                .totalItems(totalItems)
                .build();
    }

    /**
     * 创建失败事件
     */
    public static VariationProgressEvent failed(String error) {
        return VariationProgressEvent.builder()
                .stage(Stage.FAILED)
                .progress(0)
                .message(Stage.FAILED.getDefaultMessage())
                .error(error)
                .build();
    }
}
