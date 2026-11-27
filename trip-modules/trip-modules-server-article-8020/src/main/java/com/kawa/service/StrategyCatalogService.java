package com.kawa.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.kawa.entity.StrategyCatalog;
import com.kawa.vo.StrategyCatalogGroup;

import java.util.List;

/**
 *
 */
public interface StrategyCatalogService extends IService<StrategyCatalog> {

    //营运端-添加攻略文章时候展示 攻略分类列表
    List<StrategyCatalogGroup> groups();
}
