package com.kawa.interceptor;


import com.kawa.anno.RequireLogin;
import com.kawa.entity.UserInfo;
import com.kawa.exception.BusinessException;
import com.kawa.key.UserRedisKeyPrefix;
import com.kawa.utils.R;
import com.kawa.utils.RedisCache;
import com.kawa.vo.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 自定义请求拦截器
 * 拦截所有的请求
 */
@Component
@Slf4j
public class LoginInterceptor implements HandlerInterceptor {

    @Autowired
    private RedisCache redisCache;

    @Value("${jwt.expireTime}")
    private long expireTime;

    @Value("${jwt.secret}")
    private String secret;

    /**
     * 在请求到达方法之前进行处理
     *
     * @param request  请求
     * @param response 响应
     * @param handler  处理器
     * @return
     * @throws Exception
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        //判断请求放问的 接口 上 是否存在 自定义注解 @需要登陆注解 @RequireLogin
        if (isAnnotated(handler)) {
            //不需要登陆
            return true;
        }
        //需要登陆

        // 1. 从请求头中拿到 jwt token
        String token = request.getHeader(LoginUser.TOKEN_HEADER);
        // 2. 基于 jwt sdk 解析 token, 如果解析失败直接抛出异常
        Jws<Claims> jws = null;
        try {
            jws = Jwts.parser()
                    .setSigningKey(secret)
                    .parseClaimsJws(token);
        } catch (Exception e) {
            log.warn("[登录拦截] jwt token 解析失败", e);
            e.printStackTrace();
            throw new BusinessException(505, "用户未认证");
        }

        Claims claims = jws.getBody();

        String phone = (String) claims.get(LoginUser.LOGIN_USER_REDIS_PHONE);

        String userLoginKey = UserRedisKeyPrefix.USER_LOGIN_INFO_STRING.fullKey(phone);
        UserInfo loginUser = redisCache.getCacheObject(userLoginKey);

        // 3. 获取 token 中登录时间数据, 判断是否已经过期
        // 5. 如果已经过期, 抛出异常
        if (loginUser == null) {
            throw new BusinessException(R.CODE_ERROR_PARAM, "登录过期");
        }

        // redis登录用户续期
        // 重新计算过期时间后, 再次设置到 Redis 中, 就覆盖原来 Redis 中的对象
        // 4. 从 redis 中获取数据, 如果能拿到说明没有过期, 如果拿不到, 说明已经过期了
        // 重新计算过期时间后, 再次设置到 Redis 中, 就覆盖原来 Redis 中的对象
        //redisCache.setCacheObject(userLoginKey, loginUser, expireTime, TimeUnit.MINUTES);

        // 5. 其他情况就放行
        return true;
    }

    /**
     * 注解区分认证拦截接口
     *
     * @param handler
     * @return boolen
     * true  不需要登陆
     * false 需要登陆
     */
    private boolean isAnnotated(Object handler) {

        // 0. 判断一个接口是否需要进行登录拦截
        // 0.1 判断 handler 是否是 HandlerMethod 实例, 如果不是, 直接放行
        if (!(handler instanceof HandlerMethod)) {
            // handler => 静态资源
            // handler => CORS 的预请求
            return true;
        }

        // 0.2 将 handler 对象转换为 HandlerMethod 对象
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        // 0.3 从 HandlerMethod 对象中获取对应的 Controller 对象
        Class<?> c = handlerMethod.getBeanType();
        // 0.4 分别从 Controller 和 HandlerMethod 上获取 @RequireLogin 注解
        //该注解是存在类上面
        RequireLogin classAnno = c.getAnnotation(RequireLogin.class);
        //该注解是存在方法上面
        RequireLogin methodAnno = handlerMethod.getMethodAnnotation(RequireLogin.class);

        // 0.5 如果一个都拿不到, 直接放行
        if (classAnno == null && methodAnno == null) {
            return true;
        }

        return false;
    }
}
