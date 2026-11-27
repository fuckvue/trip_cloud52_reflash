package com.kawa.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.kawa.entity.Destination;
import com.kawa.entity.Strategy;
import com.kawa.entity.Travel;
import com.kawa.qo.DestinationQuery;

import java.util.List;

/**
 *
 */
public interface DestinationService extends IService<Destination> {


    //运营端-分页查询目的地
    Page<Destination> DestinationPage(DestinationQuery qo);

    //运营端-导航栏查询
    List<Destination> toasts(Long destId);

    //用户端-热门目的地-目的集合
    List<Destination> hotList(Long rid);

    List<Destination> getToastsDestination(Long destId);

    //用户端-游记详情-根据目的地id-查询浏攻略览数前3名
    List<Strategy> strategiesViewnnumTop3(Long destId);

}
