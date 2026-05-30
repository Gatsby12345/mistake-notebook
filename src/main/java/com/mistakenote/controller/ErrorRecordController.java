package com.mistakenote.controller;

import com.mistakenote.entity.param.DeleteErrorRecordRequest;
import com.mistakenote.entity.param.ReviewErrorRecordRequest;
import com.mistakenote.entity.vo.ResultEntity;
import com.mistakenote.service.ErrorRecordService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 错误记录 REST API 控制器
 * <p>
 * 提供错误记录的管理接口，包括：
 * - 标记错误记录为已复习
 * - 删除错误记录
 * <p>
 * 所有接口返回统一的 REST 响应格式
 *
 * @author mistake-note
 * @version 1.0.0
 * @see ErrorRecordService
 */
@RestController
@RequestMapping("/api/error-records")
public class ErrorRecordController {

    @Resource
    private ErrorRecordService errorRecordService;

    /**
     * 标记错误记录为已复习
     * <p>
     * 将指定的错误记录标记为已复习状态，并记录复习时间
     *
     * @param request 标记复习请求，包含错误记录ID
     * @return 空响应表示成功
     */
    @PostMapping("/review")
    public ResultEntity<Void> markAsReviewed(@RequestBody ReviewErrorRecordRequest request) {
        errorRecordService.markAsReviewed(request.getId());
        return ResultEntity.success();
    }

    /**
     * 删除错误记录
     * <p>
     * 删除指定的错误记录
     *
     * @param request 删除请求，包含错误记录ID
     * @return 空响应表示成功
     */
    @PostMapping("/delete")
    public ResultEntity<Void> delete(@RequestBody DeleteErrorRecordRequest request) {
        errorRecordService.delete(request.getId());
        return ResultEntity.success();
    }
}
