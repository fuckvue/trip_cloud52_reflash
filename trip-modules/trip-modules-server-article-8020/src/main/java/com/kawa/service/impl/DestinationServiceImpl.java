package com.kawa.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kawa.entity.Destination;
import com.kawa.entity.Region;
import com.kawa.entity.Strategy;
import com.kawa.mapper.DestinationMapper;
import com.kawa.mapper.RegionMapper;
import com.kawa.mapper.StrategyMapper;
import com.kawa.qo.DestinationQuery;
import com.kawa.service.DestinationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 *
 */
@Service
public class DestinationServiceImpl extends ServiceImpl<DestinationMapper, Destination>
        implements DestinationService {

    @Autowired
    private DestinationMapper destinationMapper;

    @Autowired
    private RegionMapper regionMapper;

    @Autowired
    private StrategyMapper strategyMapper;

    /**
     * 运营端-分页查询目的地
     *
     * @param qo
     * @return
     */
    @Override
    public Page<Destination> DestinationPage(DestinationQuery qo) {
        // 分页对象
        Page<Destination> page = new Page<>(qo.getCurrent(), qo.getSize());
        // 查询构造对象
        QueryWrapper<Destination> queryWrapper = new QueryWrapper<>();
        // 1 如果 parentId == null 查询所有数据进行分页
        queryWrapper.isNull(qo.getParentId() == null, "parent_id");

        // 2 如果 parentId != null 根据parentId作为条件进行查询并分页
        queryWrapper.eq(qo.getParentId() != null, "parent_id", qo.getParentId());


        // 3 如果 keyword != null && keyword != "" 再根据  keyword 进行条件查询
        queryWrapper.like(qo.getKeyword() != null, "name", qo.getKeyword());

        //父id为空情况
        //select * from destination where parentid is null and keyword = '中国' limit 0,10

        //父id为空情况
        //select * from destination where parentid = 1 and keyword = '中国' limit 0, 10


        Page<Destination> destinationPage = destinationMapper.selectPage(page, queryWrapper);

        return destinationPage;
    }

    /**
     * 运营端-导航栏查询
     *
     * @param destId
     * @return
     */
    @Override
    public List<Destination> toasts(Long destId) {
        List<Destination> destinations = new ArrayList<>();

        while (destId != null) {
            //1 根据 destId 查询 目的地
            Destination destination = super.getById(destId);

            if (destination == null) {
                break;
            }

            //地区id 和 父id 进行赋值
            destId = destination.getParentId();

            //2 根据 目的地对象中的 父id 查询 上一级的目的地对象
            //3 封装到 list 容器中
            destinations.add(destination);
        }

        //顺序反转
        Collections.reverse(destinations);

        //4 返回list
        return destinations;

    }

    /**
     * 用户端-热门目的地-目的集合
     *
     * @param rid 地区id
     * @return
     */
    @Override
    public List<Destination> hotList(Long rid) {
        //初始容器
        List<Destination> destinationList = new ArrayList<>();

        //查询国内
        if (rid < 0) {

            //1 rid<0 查询国内数据
            destinationList = destinationMapper.hotList(rid, new ArrayList<>());

            //根据 省 地区 id 进行分组
            Map<Long, List<Destination>> map = destinationList.stream().collect(Collectors.groupingBy(Destination::getId));
            //map<Long, List<Destination>>    ===>    List<Destination>
            //转换的通用方法
            destinationList = getDestinations(map);

        } else {
            //查询国外
            //查询地区根据地区id
            Region region = regionMapper.selectById(rid);

            //拿到 引用id 集合
            List<Long> refIds = region.parseRefIds();

            destinationList = destinationMapper.hotList(rid, refIds);

            Map<Long, List<Destination>> map = destinationList.stream().collect(Collectors.groupingBy(Destination::getId));
            destinationList = getDestinations(map);
        }

        // 对每一个子目的地集合做裁剪, 只保留10条数据
//        for (Destination destination : destinationList) {
//            List<Destination> children = destination.getChildren();
//            if (children != null && children.size() > 10) {
//                destination.setChildren(children.subList(0, 10));
//            }
//        }

        return destinationList;

    }

    /**
     * 运营端-吐司查询目的地
     *
     * @param destId
     * @return
     */
    @Override
    public List<Destination> getToastsDestination(Long destId) {

        //第一次添加
        //深圳id = 357
        //深圳父id = 39

        //第二次添加
        //广东省id = 39
        //广东省父id = 1

        //第三次添加
        //中国id = 1
        //中国父id = null

        List<Destination> destinations = new ArrayList<>();

        while (destId != null) {
            //1 根据 destId 查询 目的地
            Destination destination = super.getById(destId);

            if (destination == null) {
                break;
            }

            //地区id 和 父id 进行赋值
            destId = destination.getParentId();

            //2 根据 目的地对象中的 父id 查询 上一级的目的地对象
            //3 封装到 list 容器中
            destinations.add(destination);
        }

        Collections.reverse(destinations);

        //4 返回list
        return destinations;

    }

    /**
     * 用户端-游记详情-根据目的地id-查询浏攻略览数前3名
     *
     * @param destId
     * @return
     */
    @Override
    public List<Strategy> strategiesViewnnumTop3(Long destId) {
        //根据 目的id查询 浏览数 前10名攻略信息

        QueryWrapper<Strategy> queryWrapper = new QueryWrapper<>();

        queryWrapper.eq("dest_id", destId);

        queryWrapper.orderByDesc("viewnum");

        queryWrapper.last("limit 3");

        List<Strategy> strategies = strategyMapper.selectList(queryWrapper);

        return strategies;
    }

    /**
     * 组装数据
     *
     * @param map
     * @return
     */
    private List<Destination> getDestinations(Map<Long, List<Destination>> map) {

        //map<Long, List<Destination>>    ===>    List<Destination>

        List<Destination> destinationList;//最终要返回的容器

        List<Destination> finalDestinationList = new ArrayList<>();

        // 遍历
        map.forEach((key, value) -> {
            Destination outTempDestination = new Destination();

            List<Destination> childNationList = new ArrayList<>();

            for (Destination destination : value) {
                Destination childDestination = new Destination();
                childDestination.setId(destination.getCid());
                childDestination.setName(destination.getCname());
                childNationList.add(childDestination);
            }

            outTempDestination.setId(key);
            outTempDestination.setName(value.get(0).getName());
            outTempDestination.setChildren(childNationList);

            finalDestinationList.add(outTempDestination);
        });

        //赋值
        destinationList = finalDestinationList;
        return destinationList;
    }
}



