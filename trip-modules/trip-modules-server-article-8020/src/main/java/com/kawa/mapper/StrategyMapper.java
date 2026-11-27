package com.kawa.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kawa.entity.Strategy;
import com.kawa.vo.StrategyCondition;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Entity com.kawa.entity.Strategy
 */
public interface StrategyMapper extends BaseMapper<Strategy> {

    //用户端-目的地-地区攻略的概述
    List<Strategy> groups(@Param("destId") Long destId);

    //用户端 通用的 查询国内外全部旅游攻略导航
    List<StrategyCondition> conditions(@Param("abroadNo") int abroadNo);

    //用户端  查询主题全部旅游攻略导航
    List<StrategyCondition> themCondition();

}




