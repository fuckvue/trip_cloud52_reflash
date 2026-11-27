package com.kawa.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kawa.entity.StrategyCatalog;
import com.kawa.mapper.StrategyCatalogMapper;
import com.kawa.service.StrategyCatalogService;
import com.kawa.vo.StrategyCatalogGroup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *
 */
@Service
public class StrategyCatalogServiceImpl extends ServiceImpl<StrategyCatalogMapper, StrategyCatalog>
        implements StrategyCatalogService {


    @Autowired
    private StrategyCatalogMapper strategyCatalogMapper;

    /**
     * 营运端-添加攻略文章时候展示 攻略分类列表
     *
     * @return
     */
    @Override
    public List<StrategyCatalogGroup> groups() {
        List<StrategyCatalogGroup> strategyCatalogs = strategyCatalogMapper.groups();
        return strategyCatalogs;
    }
}




