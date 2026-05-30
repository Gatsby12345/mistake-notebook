package com.mistakenote.common;

import com.mistakenote.entity.vo.PageResult;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 分页工具类
 * <p>
 * 提供统一的分页计算方法，消除重复的分页逻辑
 *
 * @author mistake-note
 * @version 1.0.0
 */
public final class PageUtils {

    private PageUtils() {
        // 工具类禁止实例化
        throw new AssertionError("PageUtils is a utility class");
    }

    /**
     * 计算分页偏移量
     *
     * @param page 页码（从1开始）
     * @param size 每页大小
     * @return 偏移量（从0开始）
     */
    public static int calculateOffset(int page, int size) {
        if (page < 1) {
            page = 1;
        }
        if (size < 1) {
            size = 10;
        }
        return (page - 1) * size;
    }

    /**
     * 计算总页数
     *
     * @param total 总记录数
     * @param size  每页大小
     * @return 总页数
     */
    public static int calculateTotalPages(long total, int size) {
        if (size <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) total / size);
    }

    /**
     * 标准化页码
     *
     * @param page 原始页码
     * @return 标准化后的页码（最小为1）
     */
    public static int normalizePage(int page) {
        return Math.max(1, page);
    }

    /**
     * 标准化每页大小
     *
     * @param size    原始每页大小
     * @param maxSize 最大允许值
     * @return 标准化后的每页大小
     */
    public static int normalizeSize(int size, int maxSize) {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, maxSize);
    }

    /**
     * 标准化每页大小（默认最大100）
     *
     * @param size 原始每页大小
     * @return 标准化后的每页大小
     */
    public static int normalizeSize(int size) {
        return normalizeSize(size, 100);
    }

    /**
     * 分页查询包装
     * <p>
     * 自动处理分页参数计算和分页结果构建
     *
     * @param page      页码
     * @param size      每页大小
     * @param countFunc 计数函数（返回总记录数）
     * @param queryFunc 查询函数（接收 offset 和 limit）
     * @param <T>       数据类型
     * @return 分页结果
     */
    public static <T> PageResult<T> query(int page, int size,
                                          Supplier<Long> countFunc,
                                          Function<PageParam, List<T>> queryFunc) {
        int normalizedPage = normalizePage(page);
        int normalizedSize = normalizeSize(size);

        // 先获取总数
        long total = countFunc.get();

        int offset = calculateOffset(normalizedPage, normalizedSize);
        List<T> list = queryFunc.apply(new PageParam(offset, normalizedSize));

        return PageResult.of(list, total, normalizedPage, normalizedSize);
    }

    /**
     * 分页参数记录
     * <p>
     * 包含标准化后的页码、每页大小和计算好的偏移量
     *
     * @param page   标准化后的页码（从1开始）
     * @param size   标准化后的每页大小
     * @param offset 计算好的偏移量（从0开始）
     */
    public record Pagination(int page, int size, int offset) {
        /**
         * 创建分页参数
         * <p>
         * 自动标准化页码和每页大小，并计算偏移量
         *
         * @param page 原始页码
         * @param size 原始每页大小
         * @return 分页参数对象
         */
        public static Pagination of(int page, int size) {
            int normalizedPage = normalizePage(page);
            int normalizedSize = normalizeSize(size);
            int offset = calculateOffset(normalizedPage, normalizedSize);
            return new Pagination(normalizedPage, normalizedSize, offset);
        }

        /**
         * 创建分页参数（指定最大每页大小）
         *
         * @param page    原始页码
         * @param size    原始每页大小
         * @param maxSize 最大允许值
         * @return 分页参数对象
         */
        public static Pagination of(int page, int size, int maxSize) {
            int normalizedPage = normalizePage(page);
            int normalizedSize = normalizeSize(size, maxSize);
            int offset = calculateOffset(normalizedPage, normalizedSize);
            return new Pagination(normalizedPage, normalizedSize, offset);
        }
    }

    /**
     * 分页参数（旧版本，用于兼容性）
     */
    public record PageParam(int offset, int limit) {
        /**
         * 从页码和每页大小创建
         *
         * @param page 页码（从1开始）
         * @param size 每页大小
         * @return 分页参数
         */
        public static PageParam of(int page, int size) {
            int offset = calculateOffset(page, size);
            return new PageParam(offset, size);
        }
    }
}
