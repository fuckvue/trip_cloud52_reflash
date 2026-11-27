package com.kawa.functionDemo;

/**
 * 查询优惠类型接口
 * 通用的查询方法  以前
 * if(红包){
 * <p>
 * }
 * <p>
 * if(QQvip){
 * <p>
 * }
 * <p>
 * ....
 */
public interface QueryGrantTypeService {

    //通过 红包/qq ... key查询具体优惠方式
    String getResult(String resourceId);
}
