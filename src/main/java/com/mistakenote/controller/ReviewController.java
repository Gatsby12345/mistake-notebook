package com.mistakenote.controller;

import com.mistakenote.entity.param.GetPendingSchedulesRequest;
import com.mistakenote.entity.param.GetTodayScheduleRequest;
import com.mistakenote.entity.param.UpdateReviewStatusParam;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.entity.vo.ReviewScheduleVO;
import com.mistakenote.service.ReviewAppService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 复习计划 REST API 控制器
 * <p>
 * 提供基于艾宾浩斯遗忘曲线的智能复习计划管理
 * <p>
 * 核心功能：
 * - 今日复习计划：获取今天需要复习的题目
 * - 待复习计划：获取所有未完成的复习计划
 * - 复习打卡：标记题目已复习，系统自动生成下次复习时间
 * <p>
 * 算法说明：
 * 基于艾宾浩斯遗忘曲线，复习间隔为：1, 2, 4, 7, 15, 30 天
 * 错误次数越多，间隔越短
 *
 * @author mistake-note
 * @version 1.0.0
 * @see ReviewAppService
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Resource
    private ReviewAppService reviewAppService;

    /**
     * 获取今日复习计划
     * <p>
     * 返回今天需要复习的所有题目，支持按学科筛选
     * <p>
     * 排序规则：
     * - 按优先级排序（HIGH > MEDIUM > LOW）
     * - 同优先级按计划时间排序
     *
     * @param request 查询请求，包含学科筛选（可选）
     * @return 今日复习计划列表
     */
    @PostMapping("/today")
    public ResultEntity<List<ReviewScheduleVO>> getTodaySchedule(
            @Valid @RequestBody(required = false) GetTodayScheduleRequest request) {
        String subject = request != null ? request.getSubject() : null;
        return ResultEntity.success(reviewAppService.getTodaySchedule(subject));
    }

    /**
     * 获取所有待复习计划
     * <p>
     * 返回所有未完成的复习计划（包括逾期的），支持按学科筛选
     *
     * @param request 查询请求，包含学科筛选（可选）
     * @return 待复习计划列表
     */
    @PostMapping("/pending")
    public ResultEntity<List<ReviewScheduleVO>> getPendingSchedules(
            @Valid @RequestBody(required = false) GetPendingSchedulesRequest request) {
        String subject = request != null ? request.getSubject() : null;
        return ResultEntity.success(reviewAppService.getPendingSchedules(subject));
    }

    /**
     * 完成复习
     * <p>
     * 标记题目已复习，系统会根据答题情况：
     * - 如果回答正确：生成下次复习计划
     * - 如果回答错误：更新错误记录，重新计算复习计划
     *
     * @param request 复习完成请求
     * @return 空响应表示成功
     */
    @PostMapping("/complete")
    public ResultEntity<Void> completeReview(@Valid @RequestBody UpdateReviewStatusParam request) {
        reviewAppService.updateReviewStatus(request);
        return ResultEntity.success();
    }
}
