package com.neuedu.message.interceptor;


import com.neuedu.message.service.TokenBlackListService;
import com.neuedu.message.service.ex.BusinessException;
import com.neuedu.message.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Token拦截器:
 * 1. 拦截请求，获取请求头中的token
 * 2. 验证token的合法性
 * 3.检查taken是否在黑名单中（已注销）
 * 4. 如果token合法，则放行，否则返回401
 * 简单来说：就是在接口被Controller处理前进行拦截，进行token验证并且判断是否在黑名单中，如果token合法则放行，否则返回401错误
 * 过程：
 *      前端发送请求->后端生成JWT返回->前端存token到LocalStorage中后续放到请求头`Authorization:Bearer xxx`
 *      ->拦截器获取token->验证token->放行或返回401
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final TokenBlackListService tokenBlackListService;

    // 定义两个常量：请求头名称和token前缀
    private static final String HEADER_NAME = "Authorization";
    private static final String TOKEN_PREFIX = "Bearer ";
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        /**
         * 浏览器跨域预检请求"OPTIONS"不带token，必须放行，否则后续前端所有请求都会失败
         */
        if("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = request.getHeader(HEADER_NAME);
        //注意：Bearer 有一个空格，前端漏写是非常常见的低级问题
        if(!StringUtils.hasText(token) || !token.startsWith(TOKEN_PREFIX)) {
            /**
             * 拦截器中直接throw new BusinessException() 会被全局异常处理器`RestControllerAdvice`捕获并
             * 转成统一的`Result`返回这是SpringMVC的正常机制，不需要在拦截器中手写response输出Json
             */
            throw new BusinessException("未登录，请先登陆");
        }
        // 此处需要截取token，把Bearer 前缀切掉，拿到原始JWT字符串，这个地方用length方法，改前缀时，不需要改两处
        token = token.substring(TOKEN_PREFIX.length());
        if(!jwtUtil.validateToken(token)) {
            throw new BusinessException("token无效，请重新登录");
        }
        // 检查token是否在黑名单中（是否已注销）
        if(tokenBlackListService.isBlackListed(token)) {
            throw new BusinessException("token已失效，请重新登录");
        }
        // 把管理员id放进request请求中，后续controller需要时可以直接取
        request.setAttribute("adminId", jwtUtil.parseToken(token));
        log.debug("JWT校验通过，adminId={}", request.getAttribute("adminId"));
        return true;
    }
}
