package com.kawa.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kawa.entity.StrategyTheme;
import com.kawa.qo.QueryObject;
import com.kawa.service.StrategyThemeService;
import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/strategies")
@Slf4j
public class StrategyThemeController {


    @Autowired
    private StrategyThemeService strategyThemeService;

    /**
     * 营运端-攻略主题分页
     */
    @GetMapping("/themes/query")
    public R<Page<StrategyTheme>> page(QueryObject qo) {
        Page<StrategyTheme> page = new Page<>(qo.getCurrent(), qo.getSize());

        QueryWrapper<StrategyTheme> qw = new QueryWrapper<StrategyTheme>()
                .like(!StringUtils.isEmpty(qo.getKeyword()), "name", qo.getKeyword())
                .orderByAsc("seq");

        Page<StrategyTheme> strategyThemePage = strategyThemeService.page(page, qw);

        return R.ok(strategyThemePage);
    }


    /**
     * 营运端-添加攻略主题
     */
    @PostMapping("/themes/save")
    public R<Boolean> save(StrategyTheme strategyTheme) {
        return R.ok(strategyThemeService.save(strategyTheme));
    }

    /**
     * 营运端-攻略主题详情
     */
    @GetMapping("/themes/detail")
    public R<StrategyTheme> detail(Long id) {
        return R.ok(strategyThemeService.getById(id));
    }

    /**
     * 营运端-编辑攻略主题
     */
    @PostMapping("/themes/update")
    public R<Boolean> update(StrategyTheme strategyTheme) {
        return R.ok(strategyThemeService.updateById(strategyTheme));
    }


    /**
     * 营运端-删除攻略主题
     */
    @PostMapping("/themes/delete/{id}")
    public R<Boolean> update(@PathVariable Long id) {
        return R.ok(strategyThemeService.removeById(id));
    }


    /**
     * 营运端-查询所有的攻略主题
     */
    @GetMapping("/themes/list")
    public R<List<StrategyTheme>> update() {
        return R.ok(strategyThemeService.list());
    }

}
