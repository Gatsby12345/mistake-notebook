package com.mistakenote.common;

import com.mistakenote.exception.BusinessException;

import java.util.function.Function;

/**
 * 数据访问层辅助工具类
 * <p>
 * 提供统一的数据库操作辅助方法，减少重复的空检查和异常处理代码
 *
 * @author mistake-note
 * @version 1.0.0
 */
public final class RepositoryHelper {

    private RepositoryHelper() {
        // 工具类禁止实例化
    }

    /**
     * 根据ID查询实体，不存在时抛出业务异常
     * <p>
     * 替代以下重复模式：
     * <pre>
     * T entity = mapper.selectById(id);
     * if (entity == null) {
     *     throw new BusinessException("xxx不存在");
     * }
     * </pre>
     *
     * @param finder     查询函数，如 mapper::selectById
     * @param id         实体ID
     * @param entityName 实体名称（用于异常信息）
     * @param <T>        实体类型
     * @param <ID>       ID类型
     * @return 查询到的实体（非空）
     * @throws BusinessException 实体不存在时抛出
     */
    public static <T, ID> T findByIdOrThrow(Function<ID, T> finder, ID id, String entityName) {
        T entity = finder.apply(id);
        if (entity == null) {
            throw new BusinessException(entityName + "不存在: " + id);
        }
        return entity;
    }

    /**
     * 检查数据库操作影响行数，为0时抛出业务异常
     * <p>
     * 替代以下重复模式：
     * <pre>
     * int updated = mapper.update(...);
     * if (updated == 0) {
     *     throw new BusinessException("xxx失败，记录不存在");
     * }
     * </pre>
     *
     * @param affected  实际影响行数
     * @param operation 操作名称（用于异常信息）
     * @throws BusinessException 影响行数为0时抛出
     */
    public static void checkAffectedRows(int affected, String operation) {
        if (affected == 0) {
            throw new BusinessException(operation + "失败，记录不存在");
        }
    }

    /**
     * 检查数据库操作影响行数，为0时抛出业务异常（带详细信息）
     *
     * @param affected  实际影响行数
     * @param operation 操作名称
     * @param detail    详细信息（如记录ID）
     * @throws BusinessException 影响行数为0时抛出
     */
    public static void checkAffectedRows(int affected, String operation, String detail) {
        if (affected == 0) {
            throw new BusinessException(operation + "失败，" + detail);
        }
    }
}
