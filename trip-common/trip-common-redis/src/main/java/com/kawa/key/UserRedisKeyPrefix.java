package com.kawa.key;


import java.util.concurrent.TimeUnit;

/**
 * 用户redis常量类
 */
public class UserRedisKeyPrefix extends BaseKeyPrefix {

    //用户数据map
    public static final UserRedisKeyPrefix STRATEGIES_STAT_DATA_MAP =
            new UserRedisKeyPrefix("STRATEGIES:STAT:DATA");

    //用户 注册 验证码
    public static final UserRedisKeyPrefix USER_REGISTER_VERIFY_CODE_STRING =
            new UserRedisKeyPrefix("USERS:REGISTER:VERIFY_CODE", 30L, TimeUnit.MINUTES);

    //用户 登陆信息
    public static final UserRedisKeyPrefix USER_LOGIN_INFO_STRING =
            new UserRedisKeyPrefix("USERS:LOGIN:INFO", 30L, TimeUnit.MINUTES);

    public UserRedisKeyPrefix(String prefix) {
        super(prefix);
    }

    public UserRedisKeyPrefix(String prefix, Long timeout, TimeUnit unit) {
        super(prefix, timeout, unit);
    }
}
