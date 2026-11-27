package com.kawa.service;

/**
 *
 */
public interface SmsService {


    /**
     * 发送短信验证码
     *
     * @param phone
     * @return
     */
    Boolean register(String phone);

}
