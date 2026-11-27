package com.kawa.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kawa.components.AuthenticationUtils;
import com.kawa.entity.UserFavorStrategies;
import com.kawa.entity.UserInfo;
import com.kawa.exception.BusinessException;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.key.UserRedisKeyPrefix;
import com.kawa.mapper.UserFavorStrategiesMapper;
import com.kawa.service.UserFavorStrategiesService;
import com.kawa.utils.RedisCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 *
 */
@Service
public class UserFavorStrategiesServiceImpl extends ServiceImpl<UserFavorStrategiesMapper, UserFavorStrategies>
        implements UserFavorStrategiesService {


    @Autowired
    private AuthenticationUtils authenticationUtils;

    @Autowired
    private UserFavorStrategiesMapper userFavorStrategiesMapper;

    @Autowired
    private RedisCache redisCache;

    /**
     * 用户端-攻略详情-用户添加收藏
     *
     * @param sid
     * @return
     */
    @Override
    public Boolean favorStrategies(Long sid) {
        // 1. 获取当前登录的用户
        UserInfo user = authenticationUtils.getUser();

        if (null == user) {
            throw new BusinessException(5001, "用户未登录");
        }

        // 2. 获取当前用户收藏的文章列表
        QueryWrapper<UserFavorStrategies> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", user.getId());
        queryWrapper.eq("strategy_id", sid);
        UserFavorStrategies userFavorStrategies = userFavorStrategiesMapper.selectOne(queryWrapper);

        // 3. 判断当前用户是否已经收藏过该文章
        if (userFavorStrategies != null) {
            // 4. 收藏过 => 取消收藏, 数量-1
            userFavorStrategiesMapper.delete(queryWrapper);
            //redis - 数据
            redisCache.hashIncrement(UserRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP, "favornum", -1, sid + "");

            return false;
        }

        // 5. 没收藏 => 收藏, 数量+1
        UserFavorStrategies userFavor = new UserFavorStrategies();
        userFavor.setUserId(user.getId());
        userFavor.setStrategyId(sid);
        userFavorStrategiesMapper.insert(userFavor);

        //redis + 数据
        redisCache.hashIncrement(UserRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP, "favornum", 1, sid + "");

        //3 redis 存 攻略id 用来 给数据同步使用
        //StrategyRedisKeyPrefix.setNewData(sid,redisCache);

        return true;

    }
}




