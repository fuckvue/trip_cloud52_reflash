package com.kawa.functionDemo;

/**
 * 优惠类型业务具体操作接口
 */
public interface GrantTypeSerive {

    /**
     * 模拟了 红包 类型的 业务操作
     *
     * @param resourceId
     * @return
     */
    public String redPaper(String resourceId);

    /**
     * 模拟了 购物券 类型的 业务操作
     *
     * @param resourceId
     * @return
     */

    public String shopping(String resourceId);

    /**
     * 模拟了 qq会员 类型的 业务操作
     *
     * @param resourceId
     * @return
     */

    public String QQVip(String resourceId);
}
