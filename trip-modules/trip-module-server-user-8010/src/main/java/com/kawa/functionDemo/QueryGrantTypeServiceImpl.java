package com.kawa.functionDemo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * 查询优惠类型业务实现类
 */
@Service
public class QueryGrantTypeServiceImpl implements QueryGrantTypeService {

    @Autowired
    private GrantTypeSerive grantTypeSerive;

    private Map<String, Function<String, String>> grantTypeMap = new HashMap<>();

    /**
     * 初始化业务分派逻辑,代替了if-else部分
     * key: 优惠券类型
     * value: lambda表达式,最终会获得该优惠券的发放方式
     */
    @PostConstruct
    public void dispatcherInit() {
        grantTypeMap.put("红包", o -> grantTypeSerive.redPaper(o));
        grantTypeMap.put("购物券", o -> grantTypeSerive.shopping(o));
        grantTypeMap.put("qq会员", o -> grantTypeSerive.QQVip(o));
    }

    @Override
    public String getResult(String o) {

        //Controller根据 优惠券类型resourceType、编码resourceId 去查询 发放方式grantType
        Function<String, String> result = grantTypeMap.get(o);

        if (result != null) {
            //传入resourceId 执行这段表达式获得String型的grantType
            return result.apply(o);
        }

        return "查询不到该优惠券的发放方式";
    }
}