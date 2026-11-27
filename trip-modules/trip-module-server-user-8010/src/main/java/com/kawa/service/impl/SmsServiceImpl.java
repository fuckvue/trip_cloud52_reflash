package com.kawa.service.impl;

import com.aliyun.dysmsapi20170525.Client;
import com.kawa.key.UserRedisKeyPrefix;
import com.kawa.service.SmsService;
import com.kawa.utils.AliyunSmsUtils;
import com.kawa.utils.RedisCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 *
 */
@Service
@Slf4j
public class SmsServiceImpl
        implements SmsService {


    @Autowired
    private AliyunSmsUtils aliyunSmsUtils;

    @Autowired
    private Client aliyunClient;

    @Value("${aliyun.dysms.templateCode}")
    private String templateCode;

    @Value("${aliyun.dysms.sign}")
    private String sign;

    @Autowired
    private RedisCache redisCache;


    /**
     * 发送短信验证码
     *
     * @param phone
     * @return
     */
    @Override
    public Boolean register(String phone) {

        //1_ 生成验证码
        String code = aliyunSmsUtils.generateVerifyCode("MATH", 4);

        //2_ 调用第三方接口发送短信
        try {
            aliyunSmsUtils.send(phone, code, aliyunClient, templateCode, sign);
        } catch (Exception e) {
            e.printStackTrace();
        }

        log.info("发送的短信验证码为{}", code);

        //3_ 将短信验证码 保存到 redis 中

        // 3. 将验证保存起来, 半小时内有效
        redisCache.setCacheObject(UserRedisKeyPrefix.USER_REGISTER_VERIFY_CODE_STRING, code, phone);

        return true;
    }
}




