package com.kawa.key;


import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 文章详情redis常量类
 */
public class StrategyDetailRedisKeyPrefix extends BaseKeyPrefix {

    //操作过的文章ids set集合  每次同步完会被清理
    public static Set operatedArticleIdSet = new HashSet();

    //记录对攻略进行 评论 阅读 收藏 分享 置顶 等操作的文章id set集合
    public static final StrategyDetailRedisKeyPrefix STRATEGIES_STAT_ARTICLE_IDS =
            new StrategyDetailRedisKeyPrefix("STRATEGIES:STAT:ARTICLE:IDS");


    public StrategyDetailRedisKeyPrefix(String prefix) {
        super(prefix);
    }

    public StrategyDetailRedisKeyPrefix(String prefix, Long timeout, TimeUnit unit) {
        super(prefix, timeout, unit);
    }
}
