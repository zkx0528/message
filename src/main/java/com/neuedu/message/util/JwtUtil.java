package com.neuedu.message.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

/**
 * Jwt工具类，用于生成、解析和效验Token
 *
 * 前端的接口有个致命的问题，游客只需要知道`post/message/audit`这个地址,用接口测试工具就能直接调用
 * 审核权限形同虚设。
 * 解决方法：管理员先登录，后端签发一个token,后续每个管理接口都要求带上这个token，后端验签通过后才放行。
 *
 * 关于Jwt:https://jwt.io/
 *
 * 什么是JWT：（JSON web taken） JSON格式的web令牌，登陆成功后后端生成一个字符串令牌返回给前端，后续每次请求
 * 都会带上这个令牌，后端识别用户身份，
 *
 * Jwt由三部分组成：Header(头部)、Payload(负载)、Signature(签名) 本质上就是一段字符串
 * 用两个点分隔`Header.Payload.Signature`
 * Header(头部)：包含令牌的类型即为Jwt令牌，以及所使用的签名算法 声明这个是HS256签名的JWT
 * Payload(负载)：业务数据，包含声明(Nimber of claims，即声明)。声明是关于实体（通常是用户）和其他数据的声明
 * 例如 管理员id，过期时间，后端验签后能取出这些数据，注意：不要放密码等敏感信息，因为任何人都能通过Base64解码取出
 * signature(签名)：用于验签，由Header和Payload通过Base64Url编码后，用点分隔，再用密钥和签名算法生成
 * 用密钥A+B计算的签名，防止篡改，密钥只在服务器端保存
 *
 * 注意：JWT不是加密，只是签名。客户端可以解出payload，但改了任意一个字符，签名对照不上后端就会拒绝。
 */
@Component
@Slf4j
public class JwtUtil {
    // 密钥
    @Value("${jwt.secret-key}") // 从配置文件中读取数据
    private String secretKey;

    // 过期时间，单位为分钟
    @Value("${jwt.expire-minute}")
    private Integer expireMinute;

    /**
     * 由配置的字符串密钥生成一个HMAC密钥
     * 注意：不能使用signWith(SignatureAlgorithm.HS256, String)那个方法的重载
     * 它会把字符串当做base64解码，配错就抛异常
     * @return
     */
    private Key getKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成token，存入token载体中
     * @return 返回的是 jwt token字符串，包含管理员ID，签发时间，过期时间，签名
     */
    public String generateToken(Long adminId) {
        Long expireMs = expireMinute * 60 * 1000L; // 转换为毫秒
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + expireMs);
        return Jwts.builder()
                .setSubject(String.valueOf(adminId)) // 设置主题为管理员id
                .setIssuedAt(now) // 设置签发时间
                .setExpiration(expireDate) // 设置过期时间
                .signWith(getKey(), SignatureAlgorithm.HS256) // 签名算法+密钥
                .compact();
    }

    /**
     * 解析token取出管理员id
     * token 非法过期会抛出异常，所有在调用前需要先校验
     注意：当前方法本身不做异常捕获，如果token过期，被篡改就直接抛出异常
     */
    public Long parseToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
        return Long.valueOf(claims.getSubject());
    }

    /**
     * 校验token是否合法（签名正确，未过期）
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getKey())
                    .build()
                    // 核心校验：1、校验签名是否被篡改，2、校验过期时间，对比当前时间，是否过期
                    .parseClaimsJws(token);
            return true;
        } catch (ExpiredJwtException e) {
            // 过期：
            log.debug("token过期: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            log.debug("token 校验异常: {}", e.getMessage());
            // 其他异常：签名不正确，格式错误，算法不匹配等
            return false;
        }
    }

    /**
     * 1、获取token的剩余过期时间(秒)
     * 用于将token加入黑名单时设置redis key的过期时间
     * @param token JWT token
     * @return 剩余秒数，如果token已过期返回0
     */
    public long getRemainingExpriseSeconds(String token) {
        try {
            // 创建一个JWT解析器，指定签名密钥和生成token使用同一个
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getKey())// 获取
                    .build()
                    .parseClaimsJws(token)// 解析并校验签名，签名出错则直接抛出异常
                    .getBody();
            // 从载荷中直接获取token的到期时间
            Date expiration = claims.getExpiration();
            // 计算剩余时间
            long remainingTime = (expiration.getTime() - System.currentTimeMillis());
            if(remainingTime <= 0) {
                log.info("token已过期，无需加入黑名单");
            }
            return remainingTime > 0 ? remainingTime / 1000 : 0;
        } catch (Exception e) {
            log.warn("解析token获取剩余时间失败，token={}",token,e);
            return 0;
        }

    }

    /**
     * 从token中获取claims，不校验过期
     * 用于黑名单场景：即可token过期也能解析出信息
     * @param token JWT token
     * @return Claims对象包含token中的声明'
     *
     *
     * Claims:jwt中的载荷的（payload）对象，本质上就是一个map用于存储jwt中携带的数据
     * * 内置标注字段：
     *  * iss: jwt签发者
     *  * sub: jwt所面向的用户
     *  * aud: 接收jwt的一方
     *  * exp: jwt的过期时间，这个过期时间必须大于签发时间
     *  * nbf: 定义在什么时间之前，该jwt都是不可用的
     *  * iat: jwt的签发时间
     *  * jti: jwt的唯一标识，用于防止jwt被重放攻击
     */
    public Claims getClaimsWithoutValidation(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

}
