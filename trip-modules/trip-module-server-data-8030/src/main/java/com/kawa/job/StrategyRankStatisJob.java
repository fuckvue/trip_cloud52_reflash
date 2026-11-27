package com.kawa.job;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.kawa.entity.Strategy;
import com.kawa.entity.StrategyRank;
import com.kawa.mapper.StrategyCopy1Mapper;
import com.kawa.mapper.StrategyRankMapper;
import com.kawa.service.StrategyRankService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 自定义定时任务类
 * 从大表 Strategy 查询 前10条数据 插入 小表 strategy_rank
 * 每隔10min执行一次
 */
@Slf4j
@Component
public class StrategyRankStatisJob {


    @Autowired
    private StrategyCopy1Mapper strategyCopy1Mapper;


    @Autowired
    private StrategyRankService strategyRankService;

    @Autowired
    private StrategyRankMapper strategyRankMapper;

    //    @Transactional(rollbackFor = Exception.class)
    //    @Scheduled(cron = "0 * * * * *")
    //@Scheduled(cron = "0/10 * * * * ?")     //每隔10s 执行一次
    public void statisRank() {

        Date now = new Date();
        String format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now);
        log.info("[攻略排行数据统计] 排行数据统计开始 >>>>>>>>>>>>>>>>>>>>{}>>>>>>>>>>>>>>>>>>>>>>>", format);

        // 1查询   国内攻略 热门前十条 数据
        List<StrategyRank> strategyChinaRankList = strategyCopy1Mapper.selectStrategyRankByAbroad(Strategy.ABROAD_NO);

        //封装数据
        for (StrategyRank strategyRank : strategyChinaRankList) {
            strategyRank.setStatisTime(now);
            strategyRank.setType(StrategyRank.TYPE_CHINA);
        }

        //保存到   小表 strategy_rank
        strategyRankService.saveBatch(strategyChinaRankList);

        // 2查询 国外攻略 热门前10条 数据
        List<StrategyRank> strategyAbroadRankList = strategyCopy1Mapper.selectStrategyRankByAbroad(Strategy.ABROAD_YES);
        //封装数据
        for (StrategyRank strategyRank : strategyAbroadRankList) {
            strategyRank.setStatisTime(now);
            strategyRank.setType(StrategyRank.TYPE_ABROAD);
        }
        //保存到   小表 strategy_rank
        strategyRankService.saveBatch(strategyAbroadRankList);


        //2查询 热门推荐攻略 热门前10条 数据
        List<StrategyRank> strategyHotRankList = strategyCopy1Mapper.selectStrategyRankHotList();
        //封装数据
        for (StrategyRank strategyRank : strategyHotRankList) {
            strategyRank.setStatisTime(now);
            strategyRank.setType(StrategyRank.TYPE_HOT);
        }
        //保存到   小表 strategy_rank
        strategyRankService.saveBatch(strategyHotRankList);

        //每隔 10s 进行删除
        // 删除这一次之前的所有数据
        QueryWrapper<StrategyRank> queryWrapper = new QueryWrapper<StrategyRank>()
                .lt("UNIX_TIMESTAMP(statis_time)", (now.getTime() - 500) / 1000);
        int delete = strategyRankMapper.delete(queryWrapper);

        log.info("[攻略排行数据统计] 排行数据统计结束, 删除旧的排行数据 >>>>>>>>>>>>>>>>>>删除了" + delete + "条>>>>>>>>>>>>>>>>>>>>>>>>>");


    }


}
