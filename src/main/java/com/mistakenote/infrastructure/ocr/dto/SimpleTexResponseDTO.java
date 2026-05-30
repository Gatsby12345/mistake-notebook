package com.mistakenote.infrastructure.ocr.dto;

import lombok.Data;

/**
 * SimpleTex OCR API 响应 DTO
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class SimpleTexResponseDTO {

    /**
     * 请求是否成功
     */
    private boolean status;

    /**
     * 错误信息（失败时）
     */
    private String message;

    /**
     * 响应数据
     */
    private Res res;

    /**
     * 响应数据对象
     */
    @Data
    public static class Res {
        /**
         * 识别结果信息
         */
        private Info info;
    }

    /**
     * 识别结果信息
     */
    @Data
    public static class Info {
        /**
         * Markdown 格式识别文本
         */
        private String markdown;
    }

    /**
     * 获取识别文本
     * <p>
     * 自动处理所有 null 判断，返回最佳可用文本
     *
     * @return 识别文本，如果无法获取则返回空字符串
     */
    public String getRecognizedText() {
        if (res == null || res.info == null) {
            return "";
        }
        return res.info.markdown != null ? res.info.markdown : res.info.toString();
    }
}
