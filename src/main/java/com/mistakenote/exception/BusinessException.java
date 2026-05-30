package com.mistakenote.exception;

import lombok.Getter;

/**
 * 业务异常
 * <p>
 * 用于表示业务逻辑错误，如：
 * - 资源不存在
 * - 参数非法
 * - 状态不允许
 * <p>
 * 业务异常会返回具体的错误信息给客户端，区别于系统异常的统一错误提示
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        super(message);
        this.code = 400;
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
        this.code = 400;
    }
}
