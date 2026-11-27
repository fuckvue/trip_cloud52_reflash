package com.kawa.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kawa.entity.Destination;
import com.kawa.entity.Strategy;
import com.kawa.entity.StrategyCatalog;
import com.kawa.qo.QueryObject;
import com.kawa.service.DestinationService;
import com.kawa.service.StrategyCatalogService;
import com.kawa.service.StrategyService;
import com.kawa.utils.R;
import com.kawa.vo.StrategyCatalogGroup;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/strategies")
@Slf4j
public class StrategyCatalogController {


    @Autowired
    private StrategyCatalogService strategyCatalogService;

    @Autowired
    private DestinationService destinationService;

    @Autowired
    private StrategyService strategyService;

    /**
     * 营运端-攻略分类分页
     */
    @GetMapping("/catalogs/query")
    public R<Page<StrategyCatalog>> page(QueryObject qo) {
        Page<StrategyCatalog> page = new Page<>(qo.getCurrent(), qo.getSize());

        QueryWrapper<StrategyCatalog> qw = new QueryWrapper<StrategyCatalog>()
                .like(!StringUtils.isEmpty(qo.getKeyword()), "name", qo.getKeyword())
                .orderByAsc("seq");

        Page<StrategyCatalog> strategyCatalogPage = strategyCatalogService.page(page, qw);

        return R.ok(strategyCatalogPage);
    }


    /**
     * 营运端-添加攻略分类
     */
    @PostMapping("/catalogs/save")
    public R<Boolean> save(StrategyCatalog strategyCatalog) {
        //1_前端传 目的地名称进来
        //2_后台通过 目的地id查询分类名称
        Destination destination = destinationService.getById(strategyCatalog.getDestId());
        strategyCatalog.setDestName(destination == null ? "" : destination.getName());
        return R.ok(strategyCatalogService.save(strategyCatalog));
    }

    /**
     * 营运端-攻略分类详情
     */
    @GetMapping("/catalogs/detail")
    public R<StrategyCatalog> detail(Long id) {
        return R.ok(strategyCatalogService.getById(id));
    }

    /**
     * 营运端-编辑攻略分类
     */
    @PostMapping("/catalogs/update")
    public R<Boolean> update(StrategyCatalog strategyCatalog) {
        //查询最新的目的地名称
        Destination destination = destinationService.getById(strategyCatalog.getDestId());
        strategyCatalog.setDestName(destination == null ? "" : destination.getName());
        return R.ok(strategyCatalogService.updateById(strategyCatalog));
    }


    /**
     * 营运端-删除攻略分类
     */
    @PostMapping("/catalogs/delete/{id}")
    public R<Boolean> update(@PathVariable Long id) {
        return R.ok(strategyCatalogService.removeById(id));
    }


    /**
     * 营运端-添加攻略文章时候展示 攻略分类列表
     */
    @GetMapping("/catalogs/groups")
    public R<List<StrategyCatalogGroup>> groups() {
        List<StrategyCatalogGroup> strategyCatalogs = strategyCatalogService.groups();
        return R.ok(strategyCatalogs);
    }


    /**
     * 运营端-攻略管理-攻略明细管理-保存攻略
     */
    @PostMapping("/save")
    public R<Boolean> saveStrategy(Strategy strategy) {
        return R.ok(strategyService.saveStrategy(strategy));
    }

}
