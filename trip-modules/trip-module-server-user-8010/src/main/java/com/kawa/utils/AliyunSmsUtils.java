package com.kawa.utils;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.dysmsapi20170525.models.SendSmsResponseBody;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kawa.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.UUID;

@Slf4j
@Component
public class AliyunSmsUtils {

    /**
     * 发送短信
     *
     * @param phone        发送的手机号
     * @param code         发送内容
     * @param smsClient    短信客户端
     * @param templateCode 短信模板
     * @param sign         短信签名
     * @throws Exception
     */
    public void send(String phone, String code, Client smsClient, String templateCode, String sign) throws Exception {
        com.aliyun.dysmsapi20170525.models.SendSmsRequest sendSmsRequest =
                new com.aliyun.dysmsapi20170525.models.SendSmsRequest().setTemplateCode(templateCode)

                        //开发者只需要关注参数即可
                        .setTemplateParam("{\"code\":\"" + code + "\"}")
                        .setPhoneNumbers(phone)
                        .setSignName(sign);


        com.aliyun.teautil.models.RuntimeOptions runtime = new com.aliyun.teautil.models.RuntimeOptions();
        // 复制代码运行请自行打印 API 的返回值
        SendSmsResponse response = smsClient.sendSmsWithOptions(sendSmsRequest, runtime);
        ObjectMapper mapper = new ObjectMapper();
        SendSmsResponseBody body = response.getBody();
        String respJson = mapper.writeValueAsString(body);
        log.info("[短信服务] 阿里云发送短信响应结果: {}", respJson);

        if (!"ok".equalsIgnoreCase(body.code)) {
            throw new BusinessException(R.CODE_SMS_ERROR, body.message);
        }
    }

    /**
     * 生成验证码
     *
     * @param type 类型
     * @param len  长度
     * @return
     */
    public String generateVerifyCode(String type, int len) {
        StringBuilder code = new StringBuilder();
        //生成数字
        if ("MATH".equalsIgnoreCase(type)) {
            Random random = new Random();
            for (int i = 0; i < len; i++) {
                code.append(random.nextInt(10));
            }
        } else {
            //生成随机字符
            String uuid = UUID.randomUUID().toString().replaceAll("-", "");
            code = new StringBuilder(uuid.substring(0, len));
        }
        log.info("[短信服务] 生成验证码 ====> type={}, len={}, code={}", type, len, code);
        return code.toString();
    }
}
