package com.kawa.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.kawa.entity.Destination;
import com.kawa.entity.Strategy;
import com.kawa.entity.Travel;
import com.kawa.qo.QueryObject;
import com.kawa.service.DestinationService;
import com.kawa.service.StrategyService;
import com.kawa.service.TravelService;
import com.kawa.utils.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/es")
public class EsFeignController {

    @Autowired
    private TravelService travelService;

    @Autowired
    private StrategyService strategyService;

    @Autowired
    private DestinationService destinationService;


    /**
     * feign-分页查询游记信息
     *
     * @param queryObject
     * @return
     */
    @PostMapping("/travelSearchList")
    public R<List<Travel>> travelSearchList(@RequestBody QueryObject queryObject) {
        QueryWrapper<Travel> queryWrapper = new QueryWrapper<>();
        int a = (queryObject.getCurrent() - 1) * queryObject.getSize();
        queryWrapper.last("limit " + a + " , " + queryObject.getSize());
        List<Travel> list = travelService.list(queryWrapper);
        return R.ok(list);
    }

    /**
     * feign-分页查询攻略信息
     *
     * @param queryObject
     * @return
     */
    @PostMapping("/strategySearchList")
    R<List<Strategy>> strategySearchList(@RequestBody QueryObject queryObject) {

        QueryWrapper<Strategy> queryWrapper = new QueryWrapper<>();
        int a = (queryObject.getCurrent() - 1) * queryObject.getSize();
        queryWrapper.last("limit " + a + " , " + queryObject.getSize());
        List<Strategy> list = strategyService.list(queryWrapper);

        return R.ok(list);
    }

    /**
     * feign-分页查询目的地
     *
     * @param queryObject
     * @return
     */
    @PostMapping("/destinationSearchList")
    public R<List<Destination>> destinationSearchList(@RequestBody QueryObject queryObject) {

        QueryWrapper<Destination> queryWrapper = new QueryWrapper<>();
        int a = (queryObject.getCurrent() - 1) * queryObject.getSize();
        queryWrapper.last("limit " + a + " , " + queryObject.getSize());
        List<Destination> list = destinationService.list(queryWrapper);

        return R.ok(list);
    }
}
