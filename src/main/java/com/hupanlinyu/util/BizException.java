package com.hupanlinyu.util;

/**
 * 业务异常：业务层抛出，边界层（Servlet）捕获并转为统一响应结构。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(400, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}