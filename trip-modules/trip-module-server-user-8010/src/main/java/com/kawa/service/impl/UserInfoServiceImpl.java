package com.kawa.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kawa.entity.UserInfo;
import com.kawa.exception.BusinessException;
import com.kawa.key.UserRedisKeyPrefix;
import com.kawa.mapper.UserInfoMapper;
import com.kawa.service.UserInfoService;
import com.kawa.utils.Md5Utils;
import com.kawa.utils.R;
import com.kawa.utils.RedisCache;
import com.kawa.vo.LoginUser;
import com.kawa.vo.LoginUserVo;
import com.kawa.vo.RegisterRequest;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;


/**
 *
 */
@Service
@Slf4j
public class UserInfoServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo>
        implements UserInfoService {


    @Autowired
    private UserInfoMapper userInfoMapper;

    @Autowired
    private RedisCache redisCache;

    @Value("${jwt.secret}")
    private String secret;


    @Value("${jwt.expireTime}")
    private long expireTime;

    /**
     * 模拟公司中 登陆系统时候 忘记密码的操作
     *
     * @param args
     */
    public static void main(String[] args) {
        String encryptPassword = Md5Utils.getMD5(111 + "18888888888");

        System.out.println("encryptPassword = " + encryptPassword);

    }

    /**
     * 注册用户
     *
     * @param registerRequest
     * @return
     */
    @Override
    public Boolean register(RegisterRequest registerRequest) {
        // 1. 基于手机号查询是否已经存在该手机号, 如果存在则返回异常
        QueryWrapper<UserInfo> queryWrapper = new QueryWrapper<>();

        queryWrapper
                .eq("phone", registerRequest.getPhone())
                .last("limit 1");

        UserInfo userInfo = userInfoMapper.selectOne(queryWrapper);

        if (userInfo != null) {
            throw new BusinessException(R.CODE_ERROR_PARAM, "该手机号已经被注册");
        }

        // 2. 从 redis 中获取验证码, 与前端传入的验证码进行校验是否一致, 如果不一致则抛出异常
        //通过拼接 前缀 +  后缀 得到完整 redis key
        String fullKey = UserRedisKeyPrefix.USER_REGISTER_VERIFY_CODE_STRING.fullKey(registerRequest.getPhone());


        log.info("校验注册验证码是否有效的key值{}", fullKey);
        String code = (String) redisCache.getCacheObject(fullKey);

        if (code == null) {
            throw new BusinessException(R.CODE_ERROR_PARAM, "验证码错误");
        }


        // 3. 将验证码从 redis 中删除
        redisCache.deleteObject(fullKey);

        // 4. 创建用户对象, 填入参数并补充其他默认值
        UserInfo user = new UserInfo();
        BeanUtils.copyProperties(registerRequest, user);

        user.setInfo("这个人很懒, 什么都没写.");
        user.setHeadImgUrl("/images/default.jpg");

        // 假如没有使用请求对象接收参数, 而是使用完整的用户对象接收参数
        // 记得一定要重新设置关键参数的默认值, 不能任由前端传递, 会出现数据被覆盖的安全问题


        String encryptPassword = Md5Utils.getMD5(registerRequest.getPassword() + registerRequest.getPhone());

        user.setPassword(encryptPassword);
        user.setState(UserInfo.STATE_NORMAL);

        // 5. 对密码进行加密操作
        // 加盐 + 散列(hash)次数

        // 6. 保存用户对象到数据库
        return userInfoMapper.insert(user) >= 1;
    }

    /**
     * 登录
     *
     * @param username
     * @param password
     * @return
     */
    @Override
    public Map<String, Object> login(String username, String password) {
        // 1. 基于用户名查询用户对象, 如果为空直接抛出异常
        LambdaQueryWrapper<UserInfo> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(UserInfo::getPhone, username);
        UserInfo userInfo = this.getOne(lambdaQueryWrapper);

        if (userInfo == null) {
            throw new BusinessException(R.CODE_ERROR_PARAM, "用户名或者密码错误");
        }

        // 2. 对前端传入的密码进行加密
        String encryptPassword = Md5Utils.getMD5(password + username);

        // 3. 校验前端密码与数据库密码是否一致, 如果不一致直接抛出异常
        if (!encryptPassword.equalsIgnoreCase(userInfo.getPassword())) {
            throw new BusinessException(R.CODE_ERROR_PARAM, "密码错误");
        }

        // 将用户信息存入到redis中 为了 达到登陆后 设置好的时间内过期效果
        UserRedisKeyPrefix loginInfoString = UserRedisKeyPrefix.USER_LOGIN_INFO_STRING;
        loginInfoString.setTimeout(expireTime);
        loginInfoString.setUnit(TimeUnit.MINUTES);

        redisCache.setCacheObject(loginInfoString, userInfo, username);

        // 4. 使用 JWT 生成 token, 往 JWT 中存入 用户基础信息
        HashMap<String, Object> payloadMap = new HashMap<>();
        payloadMap.put(LoginUser.LOGIN_USER_REDIS_PHONE, username);

        //jwt生成token
        String token = Jwts.builder().addClaims(payloadMap)
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();


        // 5. 构建 Map 对象, 存入 token 以及用户对象, 返回给前端
        payloadMap.put(LoginUser.TOKEN_HEADER, token);
        payloadMap.put("user", userInfo);

        return payloadMap;
    }
}




