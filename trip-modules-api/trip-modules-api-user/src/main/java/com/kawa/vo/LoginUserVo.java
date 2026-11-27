package com.kawa.vo;


import com.kawa.entity.UserInfo;
import lombok.Data;

@Data
public class LoginUserVo {


    //手机号常量
    public String phone;

    //Token常量
    private String token;


    private UserInfo userInfo;
}
