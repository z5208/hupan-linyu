package com.hupanlinyu.util;

/**
 * 统一响应结构（成功与失败同一结构）：
 * code=0 成功；code!=0 失败；msg 面向用户可读；data 为业务数据。
 * 说明：业务异常不携带堆栈，堆栈仅打印到服务器日志。
 */
public class Result {

    public int code;
    public String msg;
    public Object data;

    public Result() {
    }

    public Result(int code, String msg, Object data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static Result ok(Object data) {
        return new Result(0, "ok", data);
    }

    public static Result ok() {
        return new Result(0, "ok", null);
    }

    public static Result err(int code, String msg) {
        return new Result(code, msg, null);
    }

    /** 业务异常转响应 */
    public static Result err(BizException e) {
        return new Result(e.getCode(), e.getMessage(), null);
    }
}