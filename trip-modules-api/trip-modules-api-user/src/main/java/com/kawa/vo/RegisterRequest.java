package com.kawa.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 用于接收注册请求传递的参数
 */
@Getter
@Setter
public class RegisterRequest {

    /**
     * 手机号
     */
    private String phone;
    /**
     * 昵称
     */
    private String nickname;
    /**
     * 密码 明文
     */
    private String password;
    /**
     * 验证码
     */
    private String verifyCode;


}
