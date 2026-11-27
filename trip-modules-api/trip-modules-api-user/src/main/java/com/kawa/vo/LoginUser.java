package com.kawa.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

@Getter
@Setter
@ToString
public class LoginUser implements Serializable {

    //Token常量
    public static final String TOKEN_HEADER = "token";
    //uuid常量
    public static final String LOGIN_USER_REDIS_UUID = "uuid";
    //手机号常量
    public static final String LOGIN_USER_REDIS_PHONE = "phone";

    //一分钟
    public static final long MINUTES_MILLISECONDS = 60 * 1000;

    //二十分钟
    public static final long TWENTY_MILLISECONDS = 20 * MINUTES_MILLISECONDS;
    private static final long serialVersionUID = -2867071904568397169L;
    private Long id;
    private String nickname;  //昵称
    private String phone;  //手机
    private String email;  //邮箱
    private Integer gender; //性别
    private Integer level;  //用户级别
    private String city;  //所在城市
    private String headImgUrl; //头像
    private String info;  //个性签名
    private Long loginTime; // 登录时间
    private Long expireTime; // 过期时间
}
