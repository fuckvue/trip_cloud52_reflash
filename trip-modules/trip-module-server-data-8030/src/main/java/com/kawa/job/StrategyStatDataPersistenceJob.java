package com.kawa.job;


import com.kawa.entity.Strategy;
import com.kawa.feign.StrategyFeignService;
import com.kawa.key.StrategyDetailRedisKeyPrefix;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.utils.R;
import com.kawa.utils.RedisCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 攻略详情数据 定时从redis同步到mysql
 */
@Slf4j
@Component
public class StrategyStatDataPersistenceJob {

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private StrategyFeignService strategyFeignService;

    /**
     * 定时任务 同步 有操作过的攻略信息 到MySQL中
     */
    // @Scheduled(cron = "0 0 2 * * *")  //正常上线时候应该设置明天零点去执行同步
//    @Scheduled(cron = "0 */1 * * * *")  //开发测试时候可以设置每隔2分钟
    @Scheduled(cron = "0/10 * * * * ?")     //每隔10s 执行一次
    public void task() {
        log.info("[攻略数据持久化] --------------持久化数据开始--------------");

        // 1. 查询操作过的 文章id集合
        Set<Integer> strategyIdSet = redisCache.getCacheSet(StrategyDetailRedisKeyPrefix.STRATEGIES_STAT_ARTICLE_IDS.getPrefix());

        //创建空的容器
        List<Strategy> updateList = new ArrayList<>();

        if (strategyIdSet != null && strategyIdSet.size() > 0) {
            // 2. 根据文章id, 拼接 key 取出统计数据
            for (Integer strategyId : strategyIdSet) {

                // 3. 根据文章id查询 redis中存在的 详情对象
                Map<String, Object> map = redisCache.getCacheMap(StrategyRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP.fullKey(strategyId + ""));
                // 3.1 将数据封装为攻略对象, 将对象存入待更新的集合
                if (!CollectionUtils.isEmpty(map)) {
                    Strategy strategy = new Strategy();
                    strategy.setViewnum((Integer) map.get("viewnum"));
                    strategy.setSharenum((Integer) map.get("sharenum"));
                    strategy.setReplynum((Integer) map.get("replynum"));
                    strategy.setFavornum((Integer) map.get("favornum"));
                    strategy.setThumbsupnum((Integer) map.get("thumbsupnum"));
                    strategy.setId(strategyId.longValue());
                    updateList.add(strategy);
                }
            }
            // 4. 批量更新到数据库
            R<Boolean> r = strategyFeignService.batchUpdateStrategyByIds(updateList);

            System.out.println("r.getData() ========================= " + r.getData());

            if (r.checkAndGet()) {

                // 5. 删除已经更新过的成员
                redisCache.deleteObject(StrategyDetailRedisKeyPrefix.STRATEGIES_STAT_ARTICLE_IDS.getPrefix());

                // 7. 情况静态set集合
                StrategyDetailRedisKeyPrefix.operatedArticleIdSet.clear();
            }


            log.info("[攻略数据持久化] 持久化数量: {}", updateList.size());

            log.info("[攻略数据持久化] --------------持久化数据结束--------------");
        }
    }
}
