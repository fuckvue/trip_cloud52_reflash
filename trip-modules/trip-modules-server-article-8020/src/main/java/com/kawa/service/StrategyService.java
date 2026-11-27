package com.kawa.service;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.kawa.entity.Strategy;
import com.kawa.entity.StrategyRank;
import com.kawa.qo.StrategyQuery;
import com.kawa.vo.StrategyCondition;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 *
 */
public interface StrategyService extends IService<Strategy> {

    //用户端+营运端 分页查询攻略文章
    Page<Strategy> queryPage(StrategyQuery qo);

    //运营端-攻略管理-攻略明细管理-保存攻略
    boolean saveStrategy(Strategy strategy);


    //运营端+用户端 攻略详情
    Strategy detail(Long id);

    //运营端-攻略管理-攻略明细管理-上传图片
    JSONObject uploadImg(MultipartFile upload);

    //更新攻略
    boolean updateStrategy(Strategy strategy);

    //用户端-目的地-地区攻略的概述
    List<Strategy> groups(Long destId);

    //用户端-旅游攻略-全部旅游攻略导航
    Map<String, List<StrategyCondition>> conditions();

    //用户端-旅游攻略-排行榜单
    Map<String, List<StrategyRank>> ranks();

    //添加浏览数
    void addViewNum(Long id);

    //用户端-添加浏览数/回复数/点赞数/指定数/...
    void statDataIncr(String hashKey, Long id);

    //用户端-攻略详情-添加评论后刷新最新的攻略数据
    Map<String, Object> strategyData(Long id);

    //用户端-攻略详情-用户置顶 一天只能指定一次
    Boolean thumbnumIncr(Long sid);
}
