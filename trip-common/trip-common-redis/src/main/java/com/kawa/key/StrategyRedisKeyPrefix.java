package com.kawa.key;


import com.kawa.utils.RedisCache;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 攻略redis前缀操作类
 */
public class StrategyRedisKeyPrefix extends BaseKeyPrefix {

    /**
     * 通用的方法 进行同步 攻略对应的 评论数 浏览数 ...
     *
     * @param sid
     * @param redisCache
     */
    public static void setNewData(Long sid, RedisCache redisCache) {
        //抽取代码 ctrl + alt + m
        Set set = StrategyDetailRedisKeyPrefix.operatedArticleIdSet;
        set.add(sid);
        redisCache.setCacheSet(StrategyDetailRedisKeyPrefix.STRATEGIES_STAT_ARTICLE_IDS.getPrefix(), set);
    }

    //攻略统计map集合
    public static final StrategyRedisKeyPrefix STRATEGIES_STAT_DATA_MAP =
            new StrategyRedisKeyPrefix("STRATEGIES:STAT:DATA");
    //攻略排行统计map
    public static final StrategyRedisKeyPrefix STRATEGIES_TOP_MAP =
            new StrategyRedisKeyPrefix("STRATEGIES:TOP");

    //攻略数量排行统计 zset
    public static final StrategyRedisKeyPrefix STRATEGIES_STAT_COUNT_RANK_ZSET =
            new StrategyRedisKeyPrefix("STRATEGIES:STAT:COUNT:RANK");

    public StrategyRedisKeyPrefix(String prefix) {
        super(prefix);
    }

    public StrategyRedisKeyPrefix(String prefix, Long timeout, TimeUnit unit) {
        super(prefix, timeout, unit);
    }
}
