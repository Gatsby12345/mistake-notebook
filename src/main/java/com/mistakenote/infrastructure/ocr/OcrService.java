package com.mistakenote.infrastructure.ocr;

/**
 * OCR（光学字符识别）服务接口
 *
 * 提供图片文字识别能力，支持数学公式和整题识别
 *
 * 使用场景：
 * 1. 用户拍照上传错题图片
 * 2. 系统识别图片内容为可编辑文本
 * 3. 用户确认后保存到错题本
 *
 * 实现方式：
 * - 本地模式：调用 SimpleTex API
 * - 远程模式：调用 Python OCR 服务（预留扩展，可使用 PaddleOCR 等）
 *
 * @author mistake-note
 * @version 1.0.0
 * @see com.mistakenote.infrastructure.ocr.LocalOcrService
 * @see com.mistakenote.infrastructure.ocr.RemoteOcrService
 */
public interface OcrService {

    /**
     * 识别整题
     *
     * 识别包含文字和公式的完整题目
     *
     * @param image 图片二进制数据
     * @return 识别结果
     */
    OcrResult recognizeQuestion(byte[] image);

    /**
     * OCR 识别结果
     *
     * @param text    识别的纯文本内容
     * @param latex   LaTeX 格式内容（公式识别时）
     * @param success 是否识别成功
     * @param message 错误信息（失败时）
     */
    record OcrResult(String text, String latex, boolean success, String message) {

        /**
         * 创建成功结果
         *
         * @param text  识别的文本
         * @param latex LaTeX 格式
         * @return 成功的识别结果
         */
        public static OcrResult success(String text, String latex) {
            return new OcrResult(text, latex, true, null);
        }

        /**
         * 创建失败结果
         *
         * @param message 错误信息
         * @return 失败的识别结果
         */
        public static OcrResult fail(String message) {
            return new OcrResult(null, null, false, message);
        }
    }
}
