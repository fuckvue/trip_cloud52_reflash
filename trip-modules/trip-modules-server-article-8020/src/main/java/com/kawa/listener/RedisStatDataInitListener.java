package com.kawa.listener;


import com.kawa.entity.Strategy;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.service.StrategyService;
import com.kawa.utils.RedisCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.context.AnnotationConfigServletWebServerApplicationContext;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 攻略排行数据统计任务
 * 查询MySQL数据 同步到 redis中
 */
@Component
public class RedisStatDataInitListener implements ApplicationListener<ContextRefreshedEvent> {

    @Autowired
    private RedisCache redisCache;
    @Autowired
    private StrategyService strategyService;

    /**
     * 当服务启动后进行监听
     *
     * @param event
     */
    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        ApplicationContext ctx = event.getApplicationContext();
        //spring容器完全启动后 开始执行逻辑
        if (AnnotationConfigServletWebServerApplicationContext.class == ctx.getClass()) {
            System.out.println("----------------容器启动完成, 执行初始化数据----------------------");
            // 数据初始化
            // 1. 查询所有攻略数据
            // TODO 不能一次加载表中所有数据, 这样的操作在项目前期是不会有问题的, 但是最终会变成一个隐藏的大bug, 到项目后期数据量大了以后就会爆发出来
            List<Strategy> strategies = strategyService.list();
            System.out.println("[攻略统计数据初始化]");
            System.out.println("攻略数: " + strategies.size());
            int count = 0;
            // 2. 遍历攻略列表, 判断当前对象在 Redis 中是否已经存在
            for (Strategy strategy : strategies) {

                String fullKey = StrategyRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP.fullKey(strategy.getId() + "");

                //在添加redis数据前 先把redis之前的key-value 删除掉
                redisCache.deleteObject(fullKey);

                // 3. 如果不存在, 才将数据存入 Redis
                Map<String, Object> map = new HashMap<>();
                map.put("viewnum", strategy.getViewnum());
                map.put("replynum", strategy.getReplynum());
                map.put("favornum", strategy.getFavornum());
                map.put("sharenum", strategy.getSharenum());
                map.put("thumbsupnum", strategy.getThumbsupnum());
                redisCache.setCacheMap(fullKey, map);
                count++;

            }
            System.out.println("初始化条数: " + count);
            System.out.println("-----------------------数据初始化完成--------------------------");
        }
    }
}
