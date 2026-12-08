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
 * Token 拦截器:
 * 1. 拦截请求，获取请求头中的 token
 * 2. 验证 token 的合法性
 * 3.检查 token 是否在黑名单中（已注销）
 * 4. 如果 token 合法，则放行，否则返回 401
 * 简单来说：就是在接口被 Controller 处理前进行拦截，进行 token 验证并且判断是否在黑名单中，如果 token 合法则放行，否则返回 401 错误
 * 过程：
 *      前端发送请求->后端生成 JWT 返回->前端存 token 到 LocalStorage 中后续放到请求头`Authorization:Bearer xxx`
 *      ->拦截器获取 token->验证 token->放行或返回 401
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final TokenBlackListService tokenBlackListService;

    // 定义两个常量：请求头名称和 token 前缀
    private static final String HEADER_NAME = "Authorization";
    private static final String TOKEN_PREFIX = "Bearer ";

    /**
     * 在进入 Controller 之前执行：预检放行 → 取 Authorization 头 → 切前缀 → 验签 → 查黑名单 → 解析 adminId 放入 request。
     *
     * @param request  请求对象
     * @param response 响应对象
     * @param handler  目标处理方法
     * @return true 放行；抛 BusinessException 由全局异常处理器统一返回
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        /**
         * 浏览器跨域预检请求"OPTIONS"不带 token，必须放行，否则后续前端所有请求都会失败
         */
        if("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = request.getHeader(HEADER_NAME);
        //注意：Bearer 后面有一个空格，前端漏写是非常常见的低级问题
        if(!StringUtils.hasText(token) || !token.startsWith(TOKEN_PREFIX)) {
            /**
             * 拦截器中直接 throw new BusinessException() 会被全局异常处理器`RestControllerAdvice`捕获并
             * 转成统一的`Result`返回，这是 SpringMVC 的正常机制，不需要在拦截器中手写 response 输出 Json
             */
            throw new BusinessException("未登录，请先登陆");
        }
        // 此处需要截取 token，把 Bearer 前缀切掉，拿到原始 JWT 字符串，这个地方用 length 方法，改前缀时，不需要改两处
        token = token.substring(TOKEN_PREFIX.length());
        if(!jwtUtil.validateToken(token)) {
            throw new BusinessException("token无效，请重新登录");
        }
        // 检查 token 是否在黑名单中（是否已注销）
        if(tokenBlackListService.isBlackListed(token)) {
            throw new BusinessException("token已失效，请重新登录");
        }
        // 把管理员 id 放进 request 请求中，后续 controller 需要时可以直接取
        request.setAttribute("adminId", jwtUtil.parseToken(token));
        log.debug("JWT校验通过，adminId={}", request.getAttribute("adminId"));
        return true;
    }
}
