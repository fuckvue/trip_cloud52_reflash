package com.kawa.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kawa.entity.StrategyRank;
import com.kawa.service.StrategyRankService;
import com.kawa.mapper.StrategyRankMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *
 */
@Service
public class StrategyRankServiceImpl extends ServiceImpl<StrategyRankMapper, StrategyRank>
        implements StrategyRankService {

    @Override
    public List<StrategyRank> rank(int type) {
        QueryWrapper<StrategyRank> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("type", type);

        List<StrategyRank> strategyRanks = super.list(queryWrapper);

        return strategyRanks;
    }
}




