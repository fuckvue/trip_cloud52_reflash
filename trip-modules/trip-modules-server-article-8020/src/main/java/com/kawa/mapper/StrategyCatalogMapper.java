package com.kawa.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kawa.entity.StrategyCatalog;
import com.kawa.vo.StrategyCatalogGroup;

import java.util.List;

/**
 * @Entity com.kawa.entity.StrategyCatalog
 */
public interface StrategyCatalogMapper extends BaseMapper<StrategyCatalog> {

    //营运端-添加攻略文章时候展示 攻略分类列表
    List<StrategyCatalogGroup> groups();

}




