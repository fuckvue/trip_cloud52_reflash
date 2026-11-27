package com.kawa.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kawa.dto.DestinationDto;
import com.kawa.dto.TravelDto;
import com.kawa.entity.Destination;
import com.kawa.entity.Region;
import com.kawa.entity.Strategy;
import com.kawa.entity.Travel;
import com.kawa.qo.DestinationQuery;
import com.kawa.service.DestinationService;
import com.kawa.service.RegionService;
import com.kawa.service.TravelService;
import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/destinations")
@Slf4j
public class DestinationController {


    @Autowired
    private DestinationService destinationService;

    @Autowired
    private RegionService regionService;

    @Autowired
    private TravelService travelService;

    /**
     * 运营端-分页查询目的地
     */
    @GetMapping
    public R<Page<Destination>> page(DestinationQuery qo) {
        Page<Destination> page = destinationService.DestinationPage(qo);
        return R.ok(page);
    }

    /**
     * 运营端-查询所有的目的地
     */
    @GetMapping("/list")
    public R<List<Destination>> list() {
        List<Destination> list = destinationService.list();
        return R.ok(list);
    }

    /**
     * 运营端-区域管理-查看该区域下的所有目的地
     */
    @GetMapping("/{id}/destination")
    public R<List<Destination>> getDestinationsByRegionId(@PathVariable Long id) {

        //1_ 查询区域id下的 目的地关联ids 字符串
        Region region = regionService.getById(id);

        //2_ 获取区域下的目的地id集合
        List<Long> destinationIds = region.parseRefIds();

        //3_ 根据目的地id集合批量查询目的地
        List<Destination> destinationList = destinationService.listByIds(destinationIds);
        return R.ok(destinationList);
    }


    /**
     * 运营端-导航栏查询
     */
    @GetMapping("/toasts")
    public R<List<Destination>> toasts(Long destId) {
        List<Destination> destinationList = destinationService.toasts(destId);
        return R.ok(destinationList);
    }


    /**
     * 运营端-更新目的地简介
     */
    @PostMapping("/updateInfo")
    public R<Boolean> updateInfo(@RequestParam Long id, @RequestParam String info) {
        Destination destination = new Destination();
        destination.setId(id);
        destination.setInfo(info);
        return R.ok(destinationService.updateById(destination));
    }


    /**
     * 运营端-删除目的地
     *
     * @return
     */
    @PostMapping("/delete/{destId}")
    public R<?> delete(@PathVariable Long destId) {
        ArrayList<Long> ids = new ArrayList<>();
        //把要删除的一级分类id放入集合中
        ids.add(destId);
        //调用递归将一级分类下的id也加入到集合中
        this.getIds(ids, destId);
        //批量删除集合中id
        Boolean result = destinationService.removeByIds(ids);
        return R.ok(result);
    }


    /**
     * 递归方法
     */
    private void getIds(ArrayList<Long> ids, Long id) {
        //查询二级分类的对象
        QueryWrapper<Destination> wrapper = new QueryWrapper<>();
        //parent_id==数据库父id
        wrapper.eq("parent_id", id);
        List<Destination> list = destinationService.list(wrapper);
        log.info("查询二级分类的对象为{}", list);
        //遍历二级分类的对象，把二级分类的id加入到要删除的集合中
        for (Destination des : list) {
            Long id1 = des.getId();
            ids.add(id1);
            //把二级分类的每一个ID，查询它下面的子节点
            this.getIds(ids, id1);
        }
    }


    /**
     * 用户端-热门目的地-目的集合
     *
     * @return
     */
    @GetMapping("/hotList")
    public R<List<Destination>> hotList(Long rid) {
        List<Destination> regionList = destinationService.hotList(rid);
        return R.ok(regionList);
    }


    /**
     * 用户端-游记详情-根据目的地id-查询浏攻略览数前3名
     */
    @GetMapping("/strategies/viewnnumTop3")
    public R<List<Strategy>> strategiesViewnnumTop3(Long destId) {
        List<Strategy> strategies = destinationService.strategiesViewnnumTop3(destId);
        return R.ok(strategies);
    }


    /**
     * 用户端-游记详情-根据目的地id-查询游记浏览数前3名
     */
    @GetMapping("/travels/viewnnumTop3")
    public R<List<Travel>> travelsViewnnumTop3(Long destId) {
        List<Travel> travels = travelService.travelsViewnnumTop3(destId);
        return R.ok(travels);
    }

    /**
     * feign-根据地点名查询地点信息
     */
    @PostMapping("/getDestByName")
    public R<DestinationDto> getDestByName(@RequestParam String keyword) {

        QueryWrapper<Destination> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("name", keyword);

        Destination destination = destinationService.getOne(queryWrapper);
        DestinationDto destinationDto = new DestinationDto();
        BeanUtils.copyProperties(destination, destinationDto);

        return R.ok(destinationDto);
    }


    /**
     * feign-根据地名查询目的地列表
     */
    @PostMapping("/getDestinationById")
    public R<DestinationDto> getDestinationById(@RequestParam String id) {
        // 查询目的地
        Destination destination = destinationService.getById(id);
        DestinationDto destinationDto = new DestinationDto();
        BeanUtils.copyProperties(destination, destinationDto);
        return R.ok(destinationDto);
    }

}
