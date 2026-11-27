package com.kawa.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kawa.entity.StrategyCopy1;
import com.kawa.entity.StrategyRank;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Entity com.kawa.entity.StrategyCopy1
 */
public interface StrategyCopy1Mapper extends BaseMapper<StrategyCopy1> {

    //查询   国内外 攻略 热门前十条 数据
    List<StrategyRank> selectStrategyRankByAbroad(@Param("abroad") int abroad);

    //查询 热门推荐攻略 热门前10条 数据
    List<StrategyRank> selectStrategyRankHotList();


}




