package com.kawa.service;

import com.kawa.entity.StrategyRank;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 *
 */
public interface StrategyRankService extends IService<StrategyRank> {

    //用户端-旅游攻略-排行榜单
    List<StrategyRank> rank(int type);
}
