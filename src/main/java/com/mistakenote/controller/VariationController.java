package com.mistakenote.controller;

import com.mistakenote.entity.param.BatchVariationRequest;
import com.mistakenote.entity.param.GenerateVariationRequest;
import com.mistakenote.entity.param.VariationHistoryRequest;
import com.mistakenote.entity.param.VariationListRequest;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.entity.vo.VariationHistoryVO;
import com.mistakenote.entity.vo.VariationTaskVO;
import com.mistakenote.entity.vo.VariationVO;
import com.mistakenote.service.VariationService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 变式题管理 REST API 控制器
 * <p>
 * 提供变式题的生成、查询、进度订阅等接口
 *
 * @author mistake-note
 * @version 1.0.0
 * @see VariationService
 */
@Slf4j
@RestController
@RequestMapping("/api/variations")
public class VariationController {

    @Resource
    private VariationService variationService;

    /**
     * 提交变式题生成任务
     * <p>
     * 幂等设计：同一错题若有进行中的任务，直接返回现有任务
     *
     * @param request 生成请求
     * @return 任务信息
     */
    @PostMapping("/generate")
    public ResultEntity<VariationTaskVO> generate(@RequestBody @Valid GenerateVariationRequest request) {
        log.info("提交变式题生成任务: questionId={}, count={}", request.getQuestionId(), request.getCount());
        VariationTaskVO task = variationService.submitGenerationTask(request);
        return ResultEntity.success(task);
    }

    /**
     * 订阅任务进度（SSE）
     * <p>
     * 建立 SSE 连接，实时接收生成进度
     *
     * @param taskId 任务ID
     * @return SSE 发射器
     */
    @GetMapping("/progress/{taskId}")
    public SseEmitter subscribeProgress(@PathVariable String taskId) {
        log.info("订阅任务进度: taskId={}", taskId);
        return variationService.subscribeProgress(taskId);
    }

    /**
     * 查询任务状态
     *
     * @param taskId 任务ID
     * @return 任务状态
     */
    @GetMapping("/task/{taskId}")
    public ResultEntity<VariationTaskVO> getTaskStatus(@PathVariable String taskId) {
        log.info("查询任务状态: taskId={}", taskId);
        VariationTaskVO task = variationService.getTaskStatus(taskId);
        return ResultEntity.success(task);
    }

    /**
     * 查询变式题列表
     * <p>
     * 支持按错题ID或任务ID查询
     *
     * @param request 查询请求
     * @return 变式题列表
     */
    @PostMapping("/list")
    public ResultEntity<List<VariationVO>> list(@RequestBody VariationListRequest request) {
        log.info("查询变式题列表: questionId={}, taskId={}", request.getQuestionId(), request.getTaskId());
        List<VariationVO> variations = variationService.listVariations(request);
        return ResultEntity.success(variations);
    }

    /**
     * 查询某错题的最新变式题
     *
     * @param questionId 错题ID
     * @param limit      限制数量（默认5）
     * @return 变式题列表
     */
    @GetMapping("/latest/{questionId}")
    public ResultEntity<List<VariationVO>> getLatestVariations(
            @PathVariable String questionId,
            @RequestParam(required = false, defaultValue = "5") Integer limit) {
        log.info("查询最新变式题: questionId={}, limit={}", questionId, limit);
        List<VariationVO> variations = variationService.getLatestVariations(questionId, limit);
        return ResultEntity.success(variations);
    }

    /**
     * 查询某错题是否有正在进行的任务
     *
     * @param questionId 错题ID
     * @return 正在进行的任务，没有则返回 null
     */
    @GetMapping("/running/{questionId}")
    public ResultEntity<VariationTaskVO> getRunningTaskByQuestionId(@PathVariable String questionId) {
        log.info("查询正在进行的任务: questionId={}", questionId);
        VariationTaskVO task = variationService.getRunningTaskByQuestionId(questionId);
        return ResultEntity.success(task);
    }

    /**
     * 批量提交变式题生成任务
     * <p>
     * 为多个错题同时提交生成任务
     *
     * @param request 批量生成请求
     * @return 批量任务ID
     */
    @PostMapping("/batch/generate")
    public ResultEntity<Map<String, String>> batchGenerate(@RequestBody @Valid BatchVariationRequest request) {
        log.info("提交批量变式题生成任务: questionCount={}, countPerQuestion={}",
                request.getQuestionIds().size(), request.getCountPerQuestion());
        String batchId = variationService.submitBatchGenerationTask(
                request.getQuestionIds(), request.getCountPerQuestion());
        return ResultEntity.success(Map.of("batchId", batchId));
    }

    /**
     * 订阅批量任务进度（SSE）
     * <p>
     * 建立 SSE 连接，实时接收批量生成进度
     *
     * @param batchId 批量任务ID
     * @return SSE 发射器
     */
    @GetMapping("/batch/progress/{batchId}")
    public SseEmitter subscribeBatchProgress(@PathVariable String batchId) {
        log.info("订阅批量任务进度: batchId={}", batchId);
        return variationService.subscribeBatchProgress(batchId);
    }

    /**
     * 查询变式题历史列表
     * <p>
     * 支持按学科筛选，分页查询
     *
     * @param request 查询请求
     * @return 变式题历史列表
     */
    @PostMapping("/history")
    public ResultEntity<List<VariationHistoryVO>> listHistory(@RequestBody @Valid VariationHistoryRequest request) {
        log.info("查询变式题历史: subject={}, page={}, size={}", request.getSubject(), request.getPage(), request.getSize());
        List<VariationHistoryVO> list = variationService.listVariationHistory(
                request.getSubject(), request.getPage(), request.getSize());
        long total = variationService.countVariationHistory(request.getSubject());
        return ResultEntity.successPage(list, total);
    }
}
