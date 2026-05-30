package com.mistakenote.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mistakenote.common.constant.SystemConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

/**
 * JSON 工具类
 * <p>
 * 提供统一的 JSON 序列化和反序列化方法，自动处理异常并返回默认值
 * <p>
 * 线程安全说明：ObjectMapper 在实例化后是线程安全的，
 * 只要不在运行时修改其配置（注册模块、更改序列化特性等），
 * 就可以安全地在多线程环境中共享使用。
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Slf4j
public final class JsonUtils {

    /**
     * 默认 ObjectMapper 实例
     * <p>
     * 注意：ObjectMapper 是线程安全的，但不要在使用过程中修改其配置
     */
    private static final ObjectMapper DEFAULT_MAPPER = new ObjectMapper();

    private JsonUtils() {
        // 工具类禁止实例化
    }

    /**
     * 将 JSON 字符串解析为 List
     * <p>
     * 解析失败或输入为空时返回空列表
     *
     * @param json   JSON 字符串
     * @param mapper ObjectMapper 实例
     * @param <T>    列表元素类型
     * @return 解析后的列表，失败返回空列表
     */
    public static <T> List<T> parseList(String json, ObjectMapper mapper) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            return mapper.readValue(json, new TypeReference<List<T>>() {
            });
        } catch (JsonProcessingException e) {
            log.warn("解析 JSON 列表失败: {}", json, e);
            return Collections.emptyList();
        }
    }

    /**
     * 将 JSON 字符串解析为 List（使用默认 ObjectMapper）
     *
     * @param json JSON 字符串
     * @param <T>  列表元素类型
     * @return 解析后的列表，失败返回空列表
     */
    public static <T> List<T> parseList(String json) {
        return parseList(json, DEFAULT_MAPPER);
    }

    /**
     * 将对象序列化为 JSON 字符串
     * <p>
     * 序列化失败时返回 "[]"
     *
     * @param obj    要序列化的对象
     * @param mapper ObjectMapper 实例
     * @return JSON 字符串，失败返回 "[]"
     */
    public static String toJson(Object obj, ObjectMapper mapper) {
        if (obj == null) {
            return SystemConstants.EMPTY_JSON_ARRAY;
        }
        try {
            return mapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("序列化对象失败: {}", obj.getClass().getName(), e);
            return SystemConstants.EMPTY_JSON_ARRAY;
        }
    }

    /**
     * 将对象序列化为 JSON 字符串（使用默认 ObjectMapper）
     *
     * @param obj 要序列化的对象
     * @return JSON 字符串，失败返回 "[]"
     */
    public static String toJson(Object obj) {
        return toJson(obj, DEFAULT_MAPPER);
    }
}
