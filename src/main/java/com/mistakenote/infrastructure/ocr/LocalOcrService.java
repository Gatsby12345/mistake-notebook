package com.mistakenote.infrastructure.ocr;

import com.mistakenote.infrastructure.ocr.dto.SimpleTexResponseDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * 本地 OCR 服务实现
 *
 * 基于 SimpleTex API 实现的 OCR 识别
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "mistake-notebook.service.mode", havingValue = "local", matchIfMissing = true)
public class LocalOcrService implements OcrService {

    @Value("${mistake-notebook.ocr.simpletex.api-url:https://server.simpletex.cn/api}")
    private String apiUrl;

    @Value("${mistake-notebook.ocr.simpletex.token}")
    private String token;

    @Resource
    private RestClient restClient;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 识别整题
     * <p>
     * 识别包含文字和公式的完整题目
     *
     * @param image 图片二进制数据
     * @return 识别结果，包含 Markdown 格式文本
     */
    @Override
    public OcrResult recognizeQuestion(byte[] image) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            headers.set("token", token);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(image) {
                @Override
                public String getFilename() {
                    return "image.png";
                }
            });

            String response = restClient.post()
                    .uri(apiUrl + "/simpletex_ocr")
                    .headers(h -> h.addAll(headers))
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        log.error("OCR API 请求失败: {}", res.getStatusCode());
                    })
                    .body(String.class);

            log.info("ocr识别响应:{}", response);

            if (response == null) {
                return OcrResult.fail("API 返回空响应");
            }

            SimpleTexResponseDTO dto = objectMapper.readValue(response, SimpleTexResponseDTO.class);
            if (dto.isStatus()) {
                return OcrResult.success(dto.getRecognizedText(), null);
            }
            return OcrResult.fail(dto.getMessage() != null ? dto.getMessage() : "识别失败");

        } catch (Exception e) {
            log.error("OCR 识别失败", e);
            return OcrResult.fail("识别异常: " + e.getMessage());
        }
    }
}
