package com.mistakenote.infrastructure.ocr;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 远程 OCR 服务实现（预留 Python 服务接口）
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "remote")
public class RemoteOcrService implements OcrService {
    /**
     * 识别整题（远程调用）
     * <p>
     * 调用远程 OCR 服务识别完整题目
     *
     * @param image 图片二进制数据
     * @return 识别结果
     */
    @Override
    public OcrResult recognizeQuestion(byte[] image) {
        return null;
    }
}
