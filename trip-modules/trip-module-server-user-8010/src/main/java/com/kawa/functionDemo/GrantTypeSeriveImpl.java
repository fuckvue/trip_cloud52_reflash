package com.kawa.functionDemo;//具体的逻辑操作

import org.springframework.stereotype.Service;

/**
 * 优惠类型业务具体的实现类
 */
@Service
public class GrantTypeSeriveImpl implements GrantTypeSerive {

    /**
     * 模拟了 红包 类型的 业务操作
     *
     * @param resourceId
     * @return
     */
    @Override
    public String redPaper(String resourceId) {
        //红包的发放方式
        return "每周末9点发放";
    }

    /**
     * 模拟了 购物券 类型的 业务操作
     *
     * @param resourceId
     * @return
     */
    @Override
    public String shopping(String resourceId) {
        //购物券的发放方式
        return "每周三9点发放";
    }

    /**
     * 模拟了 qq会员 类型的 业务操作
     *
     * @param resourceId
     * @return
     */
    @Override
    public String QQVip(String resourceId) {
        //qq会员的发放方式
        return "每周一0点开始秒杀";
    }
}