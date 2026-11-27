package com.kawa.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.kawa.entity.UserInfo;
import com.kawa.vo.LoginUserVo;
import com.kawa.vo.RegisterRequest;

import java.util.Map;

/**
 *
 */
public interface UserInfoService extends IService<UserInfo> {

    //注册用户
    Boolean register(RegisterRequest registerRequest);

    //用户登录
    Map<String, Object> login(String username, String password);

}
