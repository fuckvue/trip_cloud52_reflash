package com.kawa.controller;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kawa.dto.StrategyDto;
import com.kawa.entity.Strategy;
import com.kawa.entity.StrategyRank;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.qo.StrategyQuery;
import com.kawa.service.StrategyContentService;
import com.kawa.service.StrategyService;
import com.kawa.utils.R;
import com.kawa.utils.RedisCache;
import com.kawa.vo.StrategyCondition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/strategies")
@Slf4j
public class StrategyController {


    @Autowired
    private StrategyService strategyService;

    @Autowired
    private StrategyContentService strategyContentService;

    @Autowired
    private RedisCache redisCache;


    /**
     * 用户端+营运端 分页查询攻略文章
     *
     * @param qo
     * @return
     */
    @GetMapping("/query")
    public R<Page<Strategy>> query(StrategyQuery qo) {
        Page<Strategy> page = strategyService.queryPage(qo);
        return R.ok(page);
    }


    /**
     * 运营端+用户端 攻略详情
     */
    @GetMapping("/detail")
    public R<Strategy> detail(Long id, String sign) {

        //区别是 用户端访问 还是 前端访问
        if (sign != null && sign != "") {
            //添加浏览数
            strategyService.addViewNum(id);
            //redis 存 攻略id 用来 给数据同步使用
            StrategyRedisKeyPrefix.setNewData(id, redisCache);
        }


        Strategy strategy = strategyService.detail(id);
        return R.ok(strategy);
    }


    /**
     * 运营端-攻略管理-攻略明细管理-上传图片
     */
    @PostMapping("/uploadImg")
    public JSONObject uploadImg(MultipartFile upload) {
        return strategyService.uploadImg(upload);
    }


    /**
     * 运营端-攻略管理-攻略明细管理-根据id删除攻略
     */
    @PostMapping("/delete/{id}")
    public R<?> delete(@PathVariable Long id) {
        //删除攻略
        strategyService.removeById(id);
        //删除攻略内容
        strategyContentService.removeById(id);
        return R.ok();
    }

    /**
     * 运营端-攻略管理-攻略明细管理-更新攻略
     */
    @PostMapping("/update")
    public R<Boolean> update(Strategy strategy) {
        return R.ok(strategyService.updateStrategy(strategy));
    }


    /**
     * 用户端-目的下的-前三条攻略
     */
    @GetMapping("/viewnumTop3")
    public R<List<Strategy>> viewnumTop3(Long destId) {

        QueryWrapper<Strategy> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq(destId != null, "dest_id", destId);

        queryWrapper.orderByDesc("viewnum");

        queryWrapper.last("limit 3");

        List<Strategy> strategies = strategyService.list(queryWrapper);

        return R.ok(strategies);
    }


    /**
     * 用户端-目的地-地区攻略的概述
     */
    @GetMapping("/groups")
    public R<List<Strategy>> groups(Long destId) {
        List<Strategy> strategies = strategyService.groups(destId);
        return R.ok(strategies);
    }

    /**
     * 用户端-旅游攻略-全部旅游攻略导航
     */
    @GetMapping("/conditions")
    public R<Map<String, List<StrategyCondition>>> conditions() {
        Map<String, List<StrategyCondition>> map = strategyService.conditions();
        return R.ok(map);
    }

    /**
     * 用户端-旅游攻略-排行榜单
     */
    @GetMapping("/ranks")
    public R<Map<String, List<StrategyRank>>> ranks() {
        Map<String, List<StrategyRank>> map = strategyService.ranks();
        return R.ok(map);
    }


    /**
     * 用户端-攻略详情-添加评论后刷新最新的攻略数据
     * 不推荐再返回值上使用map
     */
    @GetMapping("/stat/data")
    public R<Map<String, Object>> strategyData(Long id) {
        Map<String, Object> map = strategyService.strategyData(id);
        return R.ok(map);
    }


    /**
     * 用户端-攻略详情-用户置顶 一天只能指定一次
     *
     * @param sid
     * @return
     */
    @GetMapping("/thumbnumIncr")
    public R<Boolean> thumbnumIncr(Long sid) {

        Boolean result = strategyService.thumbnumIncr(sid);

        //3 redis 存 攻略id 用来 给数据同步使用
        StrategyRedisKeyPrefix.setNewData(sid, redisCache);

        return R.ok(result);
    }

    /**
     * 通过攻略对象集合 批量更新或者添加
     *
     * @param strategyList
     * @return
     */
    @PostMapping("/batchUpdateStrategyByIds")
    public R<Boolean> batchUpdateStrategyByIds(@RequestBody List<Strategy> strategyList) {
        return R.ok(strategyService.saveOrUpdateBatch(strategyList));
    }

    /**
     * 查询所有攻略
     */
    @GetMapping("/list")
    public R<List<Strategy>> list() {
        return R.ok(strategyService.list());
    }


    /**
     * feign-根据地点名查询攻略列表信息
     *
     * @param keyword
     * @return
     */
    @PostMapping("/findStrategyByDestName")
    public R<List<StrategyDto>> findStrategyByDestName(@RequestParam String keyword) {
        QueryWrapper<Strategy> queryWrapper = new QueryWrapper<>();
        queryWrapper.like("dest_name", keyword);
        List<Strategy> strategyList = strategyService.list(queryWrapper);

        ArrayList<StrategyDto> list = new ArrayList<>();

        for (Strategy strategy : strategyList) {

            StrategyDto strategyDto = new StrategyDto();
            //转换
            BeanUtils.copyProperties(strategy, strategyDto);
            list.add(strategyDto);
        }

        return R.ok(list);
    }


    /**
     * feign 根据攻略id查询攻略信息
     *
     * @param id
     * @return
     */
    @GetMapping("/getById")
    R<StrategyDto> getStrategyById(@RequestParam String id) {

        Strategy strategy = strategyService.getById(id);

        StrategyDto strategyDto = new StrategyDto();

        //转换
        BeanUtils.copyProperties(strategy, strategyDto);

        return R.ok(strategyDto);

    }
}
