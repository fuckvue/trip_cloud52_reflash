package com.kawa.service;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.kawa.entity.Travel;
import com.kawa.qo.StrategyQuery;
import com.kawa.qo.TravelQuery;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 *
 */
public interface TravelService extends IService<Travel> {

    //用户端+营运端 分页查询游记文章
    Page<Travel> queryPage(TravelQuery qo);

    //用户端-旅游日记-根据id查询旅游日记明细
    Travel detail(Long id);

    //用户端-旅游日记-上传封面
    String coverImageUpload(MultipartFile pic);

    //用户端-旅游日记-上传内容图片
    JSONObject contentImage(MultipartFile upfile);

    //用户端-游记详情-根据目的地id-查询游记浏览数前3名
    List<Travel> travelsViewnnumTop3(Long destId);

}
