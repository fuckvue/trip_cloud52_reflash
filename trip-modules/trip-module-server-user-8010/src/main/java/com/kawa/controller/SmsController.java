package com.kawa.controller;


import com.kawa.service.SmsService;
import com.kawa.utils.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 短信控制层
 */
@RestController
@RequestMapping("/sms")
public class SmsController {


    @Autowired
    private SmsService smsService;


    /**
     * 发送短信验证码
     *
     * @param phone
     * @return
     */
    @PostMapping("/register")
    public R<Boolean> register(String phone) {
        return R.ok(smsService.register(phone));
    }

}
