package com.mistakenote.common;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 批量查询工具类
 * <p>
 * 提供统一的方法避免 N+1 查询问题，将批量 ID 查询转换为 ID -> Entity 的映射
 *
 * @author mistake-note
 * @version 1.0.0
 */
public final class BatchQueryUtil {

    private BatchQueryUtil() {
        // 工具类禁止实例化
    }

    /**
     * 批量查询并转换为 ID -> Entity 映射
     * <p>
     * 替代以下重复模式：
     * <pre>
     * List<String> ids = entities.stream().map(X::getId).toList();
     * Map<String, X> map = ids.isEmpty()
     *     ? Map.of()
     *     : mapper.selectByIds(ids).stream()
     *         .collect(Collectors.toMap(X::getId, x -> x));
     * </pre>
     *
     * @param ids          ID 列表
     * @param queryFunc    批量查询函数，如 mapper::selectByIds
     * @param keyExtractor 从实体中提取 ID 的函数，如 X::getId
     * @param <T>          实体类型
     * @param <K>          ID 类型
     * @return ID -> Entity 的映射，ID 列表为空时返回空 Map
     */
    public static <T, K> Map<K, T> toMap(
            List<K> ids,
            Function<List<K>, List<T>> queryFunc,
            Function<T, K> keyExtractor) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return queryFunc.apply(ids).stream()
                .collect(Collectors.toMap(
                        keyExtractor,
                        Function.identity(),
                        (a, b) -> a  // 处理可能的重复键
                ));
    }

    /**
     * 批量查询并转换为 ID -> Entity 映射（带过滤）
     * <p>
     * 在转换为 Map 之前先对查询结果进行过滤
     *
     * @param ids          ID 列表
     * @param queryFunc    批量查询函数
     * @param keyExtractor 从实体中提取 ID 的函数
     * @param filter       过滤函数
     * @param <T>          实体类型
     * @param <K>          ID 类型
     * @return ID -> Entity 的映射
     */
    public static <T, K> Map<K, T> toMap(
            List<K> ids,
            Function<List<K>, List<T>> queryFunc,
            Function<T, K> keyExtractor,
            java.util.function.Predicate<T> filter) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return queryFunc.apply(ids).stream()
                .filter(filter)
                .collect(Collectors.toMap(
                        keyExtractor,
                        Function.identity(),
                        (a, b) -> a
                ));
    }

    /**
     * 从实体列表中提取 ID 列表
     * <p>
     * 辅助方法，用于简化 ID 收集
     *
     * @param entities    实体列表
     * @param idExtractor ID 提取函数
     * @param <T>         实体类型
     * @param <K>         ID 类型
     * @return ID 列表（去重）
     */
    public static <T, K> List<K> extractIds(
            List<T> entities,
            Function<T, K> idExtractor) {
        if (entities == null || entities.isEmpty()) {
            return Collections.emptyList();
        }
        return entities.stream()
                .map(idExtractor)
                .distinct()
                .toList();
    }
}
