package com.mistakenote.controller;

import com.mistakenote.entity.param.DeleteQuestionRequest;
import com.mistakenote.entity.param.GetQuestionRequest;
import com.mistakenote.entity.param.ImageRequest;
import com.mistakenote.entity.param.PageQueryRequest;
import com.mistakenote.entity.vo.PageResult;
import com.mistakenote.entity.vo.QuestionDetailVO;
import com.mistakenote.entity.vo.QuestionListVO;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.service.QuestionService;
import com.mistakenote.service.QuestionStreamService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

/**
 * 错题管理 REST API 控制器
 * <p>
 * 提供错题的增删改查接口，包括：
 * - 错题录入（支持手动录入和 OCR 识别后录入）
 * - 错题查询（列表、详情）
 * - 错误记录（多次犯错的跟踪）
 * - 图片上传（题目图片存储）
 * <p>
 * 所有接口返回统一的 REST 响应格式
 * <p>
 * 例外说明：
 * - 文件上传接口（/from-image/stream）使用 @RequestParam 接收 MultipartFile，
 * 这是文件上传的标准做法，与常规 POST 接口使用 @RequestBody 不同
 *
 * @author mistake-note
 * @version 1.0.0
 * @see QuestionService
 */
@Slf4j
@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    @Resource
    private QuestionService questionService;

    @Resource
    private QuestionStreamService questionStreamService;

    /**
     * 获取错题详情
     *
     * @param request 获取详情请求，包含错题ID
     * @return 错题详细信息，包括历次错误记录
     */
    @PostMapping("/detail")
    public ResultEntity<QuestionDetailVO> get(@Valid @RequestBody GetQuestionRequest request) {
        return ResultEntity.success(questionService.get(request.getId()));
    }

    /**
     * 获取错题列表（分页）
     * <p>
     * 支持按学科筛选，分页查询错题列表。
     * 返回列表视图，不包含完整的题目内容，用知识点替代展示。
     *
     * @param request 分页查询请求，包含学科筛选、页码、每页大小
     * @return 分页后的错题列表，包含题型、知识点、难度等摘要信息
     */
    @PostMapping("/list")
    public ResultEntity<List<QuestionListVO>> list(@Valid @RequestBody PageQueryRequest request) {
        PageResult<QuestionListVO> result = questionService.list(request);
        return ResultEntity.successPage(result.getList(), result.getTotal());
    }

    /**
     * 删除错题
     * <p>
     * 级联删除关联的错误记录、复习计划和向量索引
     *
     * @param request 删除请求，包含错题ID
     * @return 空响应表示成功
     */
    @PostMapping("/delete")
    public ResultEntity<Void> delete(@Valid @RequestBody DeleteQuestionRequest request) {
        questionService.delete(request.getId());
        return ResultEntity.success();
    }

    /**
     * 获取图片
     * <p>
     * 根据相对路径获取存储的图片文件
     *
     * @param request 图片请求参数，包含图片相对路径
     * @return 图片二进制内容（JPEG/PNG/GIF）
     * @throws RuntimeException 图片读取失败时抛出（由 storageService.load 抛出）
     */
    @PostMapping(value = "/image", produces = {MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_GIF_VALUE})
    public byte[] getImage(@Valid @RequestBody ImageRequest request) {
        return questionService.loadImage(request.getPath());
    }

    /**
     * 图片识别并录入错题（流式进度版）
     * <p>
     * 使用 SSE 流式响应，实时推送处理进度：
     * 1. UPLOADING - 接收图片
     * 2. OCR - OCR识别
     * 3. SIMILARITY_CHECK - 相似题目检测
     * 4. TAGGING - AI标签识别
     * 5. STORING - 图片存储
     * 6. SAVING - 数据入库
     * 7. INDEXING - 建立索引
     * 8. COMPLETED - 完成
     * <p>
     * 前端使用 EventSource 接收进度事件
     *
     * @param image       题目图片文件（必填，最大10MB，仅限jpg/png/gif）
     * @param answer      正确答案（可选）
     * @param analysis    解析（可选）
     * @param wrongAnswer 错误答案（可选）
     * @return SSE 流，实时推送 UploadProgressEvent
     * @throws IOException              文件读取失败时抛出
     * @throws IllegalArgumentException 文件校验失败时抛出
     */
    @PostMapping(value = "/from-image/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter createFromImageStreaming(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "answer", required = false) String answer,
            @RequestParam(value = "analysis", required = false) String analysis,
            @RequestParam(value = "wrongAnswer", required = false) String wrongAnswer) throws IOException {
        return questionStreamService.createStreamingEmitter(image, answer, analysis, wrongAnswer);
    }
}
