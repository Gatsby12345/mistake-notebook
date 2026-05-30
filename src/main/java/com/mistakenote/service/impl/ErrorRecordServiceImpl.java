package com.mistakenote.service.impl;

import com.mistakenote.common.RepositoryHelper;
import com.mistakenote.mapper.ErrorRecordMapper;
import com.mistakenote.service.ErrorRecordService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 错误记录服务实现
 * <p>
 * 负责错误记录相关的业务逻辑：
 * - 标记错误记录为已复习
 * - 删除错误记录
 *
 * @author mistake-note
 * @version 1.0.0
 * @see ErrorRecordService
 */
@Slf4j
@Service
public class ErrorRecordServiceImpl implements ErrorRecordService {

    @Resource
    private ErrorRecordMapper errorRecordMapper;

    /**
     * 标记错误记录为已复习
     *
     * @param id 错误记录唯一标识
     * @throws RuntimeException 记录不存在或已被复习时抛出
     */
    @Override
    public void markAsReviewed(String id) {
        int updated = errorRecordMapper.markAsReviewed(id);
        RepositoryHelper.checkAffectedRows(updated, "标记错误记录为已复习", "记录不存在或已被复习");
        log.info("错误记录已标记为已复习: {}", id);
    }

    /**
     * 删除错误记录
     *
     * @param id 错误记录唯一标识
     * @throws RuntimeException 记录不存在时抛出
     */
    @Override
    public void delete(String id) {
        int deleted = errorRecordMapper.deleteById(id);
        RepositoryHelper.checkAffectedRows(deleted, "删除错误记录");
        log.info("错误记录已删除: {}", id);
    }
}
