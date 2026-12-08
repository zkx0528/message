package com.neuedu.message.common;

import lombok.Data;

/**
 * 统一的 API 响应结果封装类。
 *
 * <p>后端所有接口都返回该类型，前端只需按固定结构解析：
 * {@code code}（状态码）+ {@code message}（提示消息）+ {@code data}（业务数据）。
 *
 * @param <T> 响应数据的实际类型，例如留言 VO、登录 VO；无数据时使用 {@code Void}
 */
@Data
public class Result<T> {
    /** 状态码：200 表示成功，500 表示业务/服务器错误 */
    private Integer code;

    /** 响应消息：成功提示或错误原因，用于直接展示给前端用户 */
    private String message;

    /** 响应数据：接口返回的业务对象，类型由泛型 T 决定；无数据时为 null */
    private T data;

    /**
     * 创建一个携带数据的成功响应。
     *
     * @param data 业务数据
     * @param <T>  数据类型
     * @return code=200、message="成功"、data=传入数据 的响应对象
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("成功");
        result.setData(data);
        return result;
    }

    /**
     * 创建一个不携带数据的成功响应。
     *
     * @param <T> 数据类型
     * @return code=200、data=null 的响应对象
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 创建一个错误响应。
     *
     * @param msg 错误提示消息（业务异常的描述）
     * @param <T> 数据类型
     * @return code=500、data=null 的响应对象
     */
    public static <T> Result<T> fail(String msg) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(msg);
        return result;
    }

}
