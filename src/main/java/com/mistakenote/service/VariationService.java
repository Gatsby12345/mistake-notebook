package com.mistakenote.service;

import com.mistakenote.entity.param.GenerateVariationRequest;
import com.mistakenote.entity.param.VariationListRequest;
import com.mistakenote.entity.vo.VariationHistoryVO;
import com.mistakenote.entity.vo.VariationTaskVO;
import com.mistakenote.entity.vo.VariationVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 变式题服务接口
 * <p>
 * 提供变式题的生成、查询、进度订阅等功能
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface VariationService {

    /**
     * 提交变式题生成任务
     * <p>
     * 幂等逻辑：
     * - 若该错题存在 RUNNING/PENDING 状态的任务，直接返回该任务（不重复提交）
     *
     * @param request 生成请求
     * @return 任务信息
     */
    VariationTaskVO submitGenerationTask(GenerateVariationRequest request);

    /**
     * 订阅任务进度（SSE）
     * <p>
     * 建立 SSE 连接，实时接收生成进度
     *
     * @param taskId 任务ID
     * @return SSE发射器
     */
    SseEmitter subscribeProgress(String taskId);

    /**
     * 查询任务状态
     *
     * @param taskId 任务ID
     * @return 任务状态信息
     */
    VariationTaskVO getTaskStatus(String taskId);

    /**
     * 查询变式题列表
     * <p>
     * 支持按错题ID或任务ID查询
     *
     * @param request 查询请求
     * @return 变式题列表
     */
    List<VariationVO> listVariations(VariationListRequest request);

    /**
     * 查询某错题的最新变式题
     *
     * @param questionId 错题ID
     * @param limit      限制数量
     * @return 变式题列表
     */
    List<VariationVO> getLatestVariations(String questionId, Integer limit);

    /**
     * 查询某错题是否有正在进行的任务
     *
     * @param questionId 错题ID
     * @return 正在进行的任务，没有则返回 null
     */
    VariationTaskVO getRunningTaskByQuestionId(String questionId);

    /**
     * 提交批量变式题生成任务
     * <p>
     * 为多个错题同时提交生成任务
     *
     * @param questionIds      错题ID列表
     * @param countPerQuestion 每题生成数量
     * @return 批量任务ID
     */
    String submitBatchGenerationTask(List<String> questionIds, int countPerQuestion);

    /**
     * 订阅批量任务进度（SSE）
     * <p>
     * 建立 SSE 连接，实时接收批量生成进度
     *
     * @param batchId 批量任务ID
     * @return SSE发射器
     */
    SseEmitter subscribeBatchProgress(String batchId);

    /**
     * 查询变式题历史列表
     * <p>
     * 支持按学科筛选，分页查询
     *
     * @param subject 学科名称（null 表示全部）
     * @param page    页码（从1开始）
     * @param size    每页大小
     * @return 变式题历史列表（包含原题信息）
     */
    List<VariationHistoryVO> listVariationHistory(
            String subject, int page, int size);

    /**
     * 统计变式题数量
     *
     * @param subject 学科名称（null 表示全部）
     * @return 变式题总数
     */
    long countVariationHistory(String subject);
}
