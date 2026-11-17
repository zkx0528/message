package com.neuedu.message.common;

import lombok.Data;

/**
 * 统一的 API 响应结果封装类，包含状态码、消息和数据。
 * @param <T>
 */
@Data
public class Result<T> {
    private Integer code; // 状态码
    private String message; // 响应消息
    private T data; // 响应数据

    /**
     * 创建一个成功的响应结果，包含数据。
     * @param data
     * @param <T>
     * @return
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("成功");
        result.setData(data);
        return result;
    }

    /**
     * 创建一个成功的响应结果，不包含数据。
     * @param <T>
     * @return
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 创建一个错误的响应结果，包含错误消息。
     * @param msg
     * @param <T>
     * @return
     */
    public static <T> Result<T> fail(String msg) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(msg);
        return result;
    }

}
