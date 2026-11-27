package com.kawa.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kawa.entity.Region;
import com.kawa.qo.QueryObject;
import com.kawa.service.RegionService;
import com.kawa.utils.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/regions")
public class RegionController {

    @Autowired
    private RegionService regionService;


    /**
     * 运营端-分页查询区域列表
     *
     * @return
     */
    @GetMapping()
    public R<Page<Region>> page(QueryObject qo) {
        //1 分页对象
        Page<Region> page = new Page<>(qo.getCurrent(), qo.getSize());
        //2 查询构造器
        QueryWrapper<Region> queryWrapper = new QueryWrapper<>();
//        queryWrapper.eq((qo.getKeyword() != null && qo.getKeyword() != ""), "name", qo.getKeyword());
        queryWrapper.eq((!StringUtils.isEmpty(qo.getKeyword())), "name", qo.getKeyword());

        //3 执行查询
        Page<Region> regionPage = regionService.page(page, queryWrapper);
        return R.ok(regionPage);
    }

    /**
     * 运营端-保存区域
     *
     * @return
     */
    @PostMapping("/save")
    public R<Boolean> save(Region region) {
        return R.ok(regionService.save(region));
    }


    /**
     * 运营端-保存区域
     *
     * @return
     */
    @GetMapping("/detail")
    public R<Region> detail(Long id) {
        return R.ok(regionService.getById(id));
    }


    /**
     * 运营端-更新区域
     *
     * @return
     */
    @PostMapping("/update")
    public R<Boolean> update(Region region) {
        return R.ok(regionService.updateById(region));
    }

    /**
     * 运营端-删除区域
     *
     * @return
     */
    @PostMapping("/delete/{id}")
    public R<Boolean> delete(@PathVariable Long id) {
        return R.ok(regionService.removeById(id));
    }

    /**
     * 用户端-目的地-热门目的地
     */
    @GetMapping("/hotList")
    public R<List<Region>> hotList() {

        QueryWrapper<Region> qw = new QueryWrapper<Region>()
                .eq("ishot", Region.STATE_HOT) //魔法值
                .orderByAsc("seq");

        List<Region> list = regionService.list(qw);

        return R.ok(list);
    }

}
