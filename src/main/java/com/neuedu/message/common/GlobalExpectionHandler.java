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
 * 全局异常处理器
 */
@Slf4j // 日志
@RestControllerAdvice
public class GlobalExpectionHandler {
    // 1.自定义业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.info("发生业务异常，{}",e.getMessage());
        return Result.fail(e.getMessage());
    }

    //================Spring Validation 参数校验异常================
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidExpection(MethodArgumentNotValidException e) {
        // 拿到第一个错误信息返回
        FieldError fieldError = e.getBindingResult().getFieldError();
        // 拼接错误信息
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数格式失败";
        return Result.fail(message);
    }

    // 表单提交校验失败
    @ExceptionHandler(BindException.class)
    public Result<?> handleBindException(BindException e) {
        // 拿到第一个错误信息返回
        FieldError fieldError = e.getBindingResult().getFieldError();
        // 拼接错误信息
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数格式失败";
        return Result.fail(message);
    }

    // 2.兜底未知异常
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.info("发生业务异常，{}", e.getMessage());
        return Result.fail("服务器正忙，请稍后重试");
    }
}
