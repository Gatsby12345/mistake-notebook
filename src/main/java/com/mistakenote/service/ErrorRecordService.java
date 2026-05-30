package com.mistakenote.service;

/**
 * 错误记录服务接口
 * <p>
 * 提供错误记录的管理功能，包括：
 * - 查询错误记录详情
 * - 标记错误记录为已复习
 * - 删除错误记录
 *
 * @author mistake-note
 * @version 1.0.0
 */
public interface ErrorRecordService {

    /**
     * 标记错误记录为已复习
     *
     * @param id 错误记录ID
     */
    void markAsReviewed(String id);

    /**
     * 删除错误记录
     *
     * @param id 错误记录ID
     */
    void delete(String id);
}
