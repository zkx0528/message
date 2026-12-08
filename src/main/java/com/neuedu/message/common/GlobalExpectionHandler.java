package com.neuedu.message.common;

import com.neuedu.message.service.ex.BusinessException;
import jdk.jfr.Experimental;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.lang.reflect.Field;

/**
 * 全局异常处理器。
 *
 * <p>使用 {@link RestControllerAdvice} 统一拦截所有 Controller 抛出的异常，
 * 按异常类型转换为标准 {@link Result} 响应，避免把堆栈信息直接暴露给前端。
 *
 * <p>处理顺序：自定义业务异常 → 参数校验异常 → 兜底未知异常。
 */
@Slf4j // 注入日志对象 log
@RestControllerAdvice
public class GlobalExpectionHandler {

    /**
     * 1. 捕获自定义业务异常（登录失败、留言不存在、驳回理由缺失等可预期错误）。
     *
     * @param e 业务异常，message 即返回给前端的提示语
     * @return code=500 的统一响应
     */
    // 1.自定义业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.info("发生业务异常，{}", e.getMessage());
        return Result.fail(e.getMessage());
    }

    //================ Spring Validation 参数校验异常 ================

    /**
     * 捕获 @RequestBody + @Valid 注解校验失败异常（JSON 请求体校验）。
     * 只取第一个字段错误信息返回，避免把全部校验错误一次性抛出。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidExpection(MethodArgumentNotValidException e) {
        // 拿到第一个错误信息返回
        FieldError fieldError = e.getBindingResult().getFieldError();
        // 拼接错误信息：无错误时给默认提示
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数格式失败";
        return Result.fail(message);
    }

    /**
     * 捕获表单提交（form-data）校验失败异常。
     */
    // 表单提交校验失败
    @ExceptionHandler(BindException.class)
    public Result<?> handleBindException(BindException e) {
        // 拿到第一个错误信息返回
        FieldError fieldError = e.getBindingResult().getFieldError();
        // 拼接错误信息
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数格式失败";
        return Result.fail(message);
    }

    /**
     * 2. 兜底未知异常：所有未被上面方法匹配到的异常都在此处理，
     *    对外只返回通用提示，真实堆栈记录在服务端日志中。
     */
    // 2.兜底未知异常
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.info("发生业务异常，{}", e.getMessage());
        return Result.fail("服务器正忙，请稍后重试");
    }
}
