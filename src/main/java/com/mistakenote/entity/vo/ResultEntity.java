package com.mistakenote.entity.vo;

import lombok.Data;

import java.util.List;

/**
 * 统一响应结果
 * <p>
 * 所有 API 接口的统一响应格式：
 * - code: 响应码，0 表示成功，非 0 表示失败
 * - msg: 响应消息
 * - count: 总记录数（分页查询时返回）
 * - data: 响应数据
 *
 * @param <T> 数据类型
 * @author mistake-note
 * @version 1.0.0
 */
@Data
public class ResultEntity<T> {

    /**
     * 响应码，0 表示成功
     */
    private int code;

    /**
     * 响应消息
     */
    private String msg;

    /**
     * 总记录数（分页查询时使用）
     */
    private Long count;

    /**
     * 响应数据
     */
    private T data;

    /**
     * 成功响应（无数据）
     */
    public static <T> ResultEntity<T> success() {
        return success(null);
    }

    /**
     * 成功响应（带数据）
     */
    public static <T> ResultEntity<T> success(T data) {
        ResultEntity<T> result = new ResultEntity<>();
        result.setCode(0);
        result.setMsg("操作成功");
        result.setData(data);
        return result;
    }

    /**
     * 成功响应（分页数据）
     */
    public static <T> ResultEntity<List<T>> successPage(List<T> data, long count) {
        ResultEntity<List<T>> result = new ResultEntity<>();
        result.setCode(0);
        result.setMsg("操作成功");
        result.setCount(count);
        result.setData(data);
        return result;
    }

    /**
     * 错误响应
     */
    public static <T> ResultEntity<T> error(int code, String msg) {
        ResultEntity<T> result = new ResultEntity<>();
        result.setCode(code);
        result.setMsg(msg);
        return result;
    }

    /**
     * 错误响应（默认错误码 500）
     */
    public static <T> ResultEntity<T> error(String msg) {
        return error(500, msg);
    }
}
