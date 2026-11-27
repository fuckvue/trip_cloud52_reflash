package com.kawa.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.kawa.entity.UserFavorStrategies;

/**
 *
 */
public interface UserFavorStrategiesService extends IService<UserFavorStrategies> {

    //用户端-攻略详情-用户添加收藏
    Boolean favorStrategies(Long sid);

}
