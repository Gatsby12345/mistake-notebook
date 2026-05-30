package com.mistakenote.controller;

import com.mistakenote.entity.param.WeakPointsAnalysisRequest;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.entity.vo.StatisticsVO;
import com.mistakenote.entity.vo.SubjectWeakPointsVO;
import com.mistakenote.entity.vo.WeakPointAnalysisVO;
import com.mistakenote.service.AnalysisAppService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 统计分析 REST API 控制器
 * <p>
 * 提供错题数据的统计分析和可视化数据
 * <p>
 * 分析维度：
 * - 薄弱知识点分析：基于错题聚类找出薄弱环节
 * - 错误类型分布：统计各类错误的占比
 * - 整体统计：错题总数、待复习数、学科分布等
 *
 * @author mistake-note
 * @version 1.0.0
 * @see AnalysisAppService
 */
@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    @Resource
    private AnalysisAppService analysisAppService;

    /**
     * 薄弱点分析（重新分析）
     * <p>
     * 基于错题数据聚类分析，按学科分组找出薄弱知识点
     * <p>
     * 优化：批量调用 AI 生成建议，只调用一次 AI 服务
     * <p>
     * 注意：此接口调用较慢，因为需要调用 AI 服务生成建议
     *
     * @param request 薄弱点分析请求参数，可指定学科
     * @return 按学科分组的薄弱点列表
     */
    @PostMapping("/weak-points")
    public ResultEntity<List<SubjectWeakPointsVO>> analyzeWeakPoints(@RequestBody @Validated WeakPointsAnalysisRequest request) {
        return ResultEntity.success(analysisAppService.analyzeWeakPoints(request.getSubject()));
    }

    /**
     * 查询薄弱点分析结果（快速查询）
     * <p>
     * 从数据库查询已持久化的薄弱点分析结果，响应快速
     * <p>
     * 如果数据库中没有数据，返回空列表，前端应引导用户调用分析接口
     *
     * @param request 查询请求参数，可指定学科
     * @return 薄弱点分析列表
     */
    @PostMapping("/weak-points/query")
    public ResultEntity<List<WeakPointAnalysisVO>> queryWeakPoints(@RequestBody @Validated WeakPointsAnalysisRequest request) {
        return ResultEntity.success(analysisAppService.queryWeakPoints(request.getSubject()));
    }

    /**
     * 错误类型分布
     * <p>
     * 统计各类错误类型的数量和占比
     *
     * @return 错误类型 -> 数量的映射
     */
    @PostMapping("/error-types")
    public ResultEntity<Map<String, Integer>> getErrorTypeDistribution() {
        return ResultEntity.success(analysisAppService.getErrorTypeDistribution());
    }

    /**
     * 统计概览
     * <p>
     * 提供错题本的整体统计数据
     *
     * @return 统计数据
     */
    @PostMapping("/statistics")
    public ResultEntity<StatisticsVO> getStatistics() {
        return ResultEntity.success(analysisAppService.getStatistics());
    }
}
