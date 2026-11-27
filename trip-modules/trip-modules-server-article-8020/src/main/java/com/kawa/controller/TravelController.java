package com.kawa.controller;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kawa.dto.TravelDto;
import com.kawa.entity.Travel;
import com.kawa.entity.TravelContent;
import com.kawa.qo.TravelQuery;
import com.kawa.service.TravelContentService;
import com.kawa.service.TravelService;
import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/travels")
@Slf4j
public class TravelController {


    @Autowired
    private TravelService travelService;

    @Autowired
    private TravelContentService travelContentService;

    /**
     * 用户端+营运端 分页查询游记文章
     *
     * @param qo
     * @return
     */
    @GetMapping("/query")
    public R<Page<Travel>> query(TravelQuery qo) {
        Page<Travel> page = travelService.queryPage(qo);
        return R.ok(page);
    }



    /**
     * 运营端-游记管理-审核游记
     */
    @PostMapping("/audit")
    public R<Boolean> list(Long id, int state) {
        Travel travel = new Travel();
        travel.setId(id);
        travel.setState(state);
        return R.ok(travelService.updateById(travel));
    }


    /**
     * 运营端-游记管理-游记详情
     */
    @GetMapping("/content")
    public R<Travel> list(Long id) {
        //1_查询游记信息
        Travel travel = travelService.getById(id);

        //2_查询游记文本信息
        TravelContent content = travelContentService.getById(id);
        travel.setContent(content);

        return R.ok(travel);
    }

    /**
     * 运营端-游记管理-删除游记
     */
    @PostMapping("/delete/{id}")
    public R<Boolean> delete(@PathVariable Long id) {
        //1_删除游记信息
        Boolean result1 = travelService.removeById(id);

        //2_删除游记文本信息
        Boolean result2 = travelContentService.removeById(id);

        return R.ok(result1 & result2);
    }


    /**
     * 用户端-旅游日记-根据id查询旅游日记明细
     */
    @GetMapping("/detail")
    public R<Travel> detail(Long id) {
        Travel travel = travelService.detail(id);
        return R.ok(travel);
    }


    /**
     * 用户端-旅游日记-上传封面
     */
    @PostMapping("/coverImageUpload")
    public R<String> coverImageUpload(MultipartFile pic) {
        String url = null;
        url = travelService.coverImageUpload(pic);
        return R.ok(url);
    }

    /**
     * 用户端-旅游日记-上传内容图片
     */
    @PostMapping("/contentImage")
    public JSONObject contentImage(MultipartFile upfile) {
        JSONObject reslut = new JSONObject();
        reslut = travelService.contentImage(upfile);
        return reslut;

    }


    /**
     * 查询所有旅游日记
     */
    @GetMapping("/list")
    public R<List<Travel>> list() {
        return R.ok(travelService.list());
    }


    /**
     * feign-根据地名查询游记列表
     *
     * @param keyword
     * @return
     */
    @PostMapping("/findTravelByDestName")
    R<List<TravelDto>> findTravelByDestName(@RequestParam String keyword) {
        QueryWrapper<Travel> queryWrapper = new QueryWrapper<>();

        QueryWrapper<Travel> travelQueryWrapper = queryWrapper.like("dest_name", keyword);

        List<Travel> list = travelService.list(travelQueryWrapper);

        ArrayList<TravelDto> travelDtos = new ArrayList<>();

        for (Travel travel : list) {
            TravelDto travelDto = new TravelDto();
            BeanUtils.copyProperties(travel, travelDto);
            travelDtos.add(travelDto);
        }

        return R.ok(travelDtos);
    }


    /**
     * feign-根据游记id查询攻略游记
     */
    @PostMapping("/getTravelById")
    public R<TravelDto> getTravelById(@RequestParam String id) {
        // 查询游记
        Travel travel = travelService.getById(id);

        TravelDto travelDto = new TravelDto();
        BeanUtils.copyProperties(travel, travelDto);

        return R.ok(travelDto);
    }


}
