package com.kawa.components;


import com.kawa.entity.UserInfo;
import com.kawa.exception.BusinessException;
import com.kawa.key.UserRedisKeyPrefix;
import com.kawa.utils.RedisCache;
import com.kawa.vo.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 判断用户是否登录组件
 */
@Slf4j
@Component
public class AuthenticationUtils {


    @Value("${jwt.secret}")
    private String jwtSecret;

    @Autowired
    private RedisCache redisCache;

    /**
     * 拿到请求头
     *
     * @return
     */
    public static HttpServletRequest getRequest() {
        // 只要是在 Spring MVC 环境中运行, 就不可能为空
        ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attr == null) {
            throw new BusinessException("该方法只能在 Spring MVC 环境下调用!");
        }
        return attr.getRequest();
    }

    /**
     * 拿到请求的token头信息
     *
     * @return
     */
    public static String getToken() {
        return getRequest().getHeader(LoginUser.TOKEN_HEADER);
    }

    /**
     * 得到当前登录的用户
     *
     * @return
     */
    public UserInfo getUser() {

        String token = getToken();

        if (StringUtils.isEmpty(token)) {
            return null;
        }


        try {
            Jws<Claims> jwt = Jwts.parser()
                    .setSigningKey(jwtSecret)
                    .parseClaimsJws(token);

            // 3. 获取 token 中登录时间数据, 判断是否已经过期
            Claims claims = jwt.getBody();
            String phone = (String) claims.get(LoginUser.LOGIN_USER_REDIS_PHONE);
            // 4. 从 redis 中获取数据, 如果能拿到说明没有过期,
            // 如果拿不到, 说明已经过期了
            String userLoginKey = UserRedisKeyPrefix.USER_LOGIN_INFO_STRING.fullKey(phone);
            UserInfo user = redisCache.getCacheObject(userLoginKey);

            return user;
        } catch (Exception e) {
            log.warn("[认证工具] 获取用户信息失败: {}", e.getMessage());
        }

        return null;
    }

}
