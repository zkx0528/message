package com.neuedu.message.service.ex;

/**
 * 自定义业务异常类。
 *
 * <p>用于表示可预期的业务错误（账号密码错误、留言不存在、驳回理由缺失等），
 * 由全局异常处理器 {@code GlobalExpectionHandler} 捕获后转换为标准响应。
 * 继承 RuntimeException，无需在方法上声明 throws。
 */
public class BusinessException extends RuntimeException {

    /**
     * 构造业务异常。
     *
     * @param message 错误提示信息，会作为响应 message 返回给前端
     */
    public BusinessException(String message) {
        super(message);
    }

}
