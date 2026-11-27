package com.kawa.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.kawa.anno.RequireLogin;
import com.kawa.dto.UserInfoDTO;
import com.kawa.entity.UserInfo;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.service.UserFavorStrategiesService;
import com.kawa.service.UserInfoService;
import com.kawa.utils.R;
import com.kawa.utils.RedisCache;
import com.kawa.vo.LoginUserVo;
import com.kawa.vo.RegisterRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {


    @Autowired
    private UserInfoService userInfoService;

    @Autowired
    private UserFavorStrategiesService userFavorStrategiesService;

    @Autowired
    private RedisCache redisCache;

    /**
     * 手机号是否注册
     */
    @GetMapping("/phone/exists")
    public R<Boolean> checkPhoneExists(String phone) {
        //根据手机号 查询 user_info 是否存在该条数据
        QueryWrapper<UserInfo> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("phone", phone);
        UserInfo userInfo = userInfoService.getOne(queryWrapper);
        return R.ok(userInfo != null);
    }


    /**
     * 注册用户
     */
    @PostMapping("/register")
    @RequireLogin
    public R<Boolean> register(RegisterRequest registerRequest) {
        return R.ok(userInfoService.register(registerRequest));
    }


    /**
     * 用户登录
     */
    @PostMapping("/login")
    public R<Map<String, Object>> login(String username, String password) {
        Map<String, Object> map = userInfoService.login(username, password);
        return R.ok(map);
    }


    /**
     * 测试1 需要登陆 头信息要包含 token
     */
    @GetMapping("/test1")
    @RequireLogin
    public R<LoginUserVo> test1() {
        System.out.println("test1");
        return R.ok();
    }

    /**
     * 测试2 不需要登陆
     */
    @GetMapping("/test2")
    public R<LoginUserVo> test2() {
        System.out.println("test2");
        return R.ok();
    }

    /**
     * 根据用户id查询用户信息
     */
    @PostMapping("/getById")
    public R<UserInfoDTO> getById(@RequestParam Long id) {
        UserInfo userInfo = userInfoService.getById(id);
        UserInfoDTO userInfoDTO = new UserInfoDTO();

        BeanUtils.copyProperties(userInfo, userInfoDTO);

        return R.ok(userInfoDTO);
    }

    /**
     * 根据用户id查询用户信息
     */
    @PostMapping("/batchGetByIds")
    public R<List<UserInfoDTO>> batchGetByIds(@RequestParam List<Long> ids) {

        List<UserInfo> userInfos = userInfoService.listByIds(ids);

        List<UserInfoDTO> userInfoDTOS = new ArrayList<>();

        for (UserInfo userInfo : userInfos) {
            UserInfoDTO userInfoDTO = new UserInfoDTO();
            BeanUtils.copyProperties(userInfo, userInfoDTO);
            userInfoDTOS.add(userInfoDTO);
        }

        return R.ok(userInfoDTOS);

    }

    /**
     * 用户端-攻略详情-用户添加收藏
     */
    @PostMapping("/favor/strategies")
    public R<Boolean> favorStrategies(Long sid) {
        Boolean reslut = userFavorStrategiesService.favorStrategies(sid);

        //3 redis 存 攻略id 用来 给数据同步使用
        StrategyRedisKeyPrefix.setNewData(sid, redisCache);
        return R.ok(reslut);
    }


    /**
     * feign-系统服务-搜索初始化-分页查询所有的用户信息
     */
    @PostMapping("/getAllUser")
    public R<List<UserInfo>> getAllUser(@RequestParam("current") Integer current, @RequestParam("size") Integer size) {
        QueryWrapper<UserInfo> queryWrapper = new QueryWrapper<>();
        int a = (current - 1) * size;
        queryWrapper.last("limit " + a + "," + size);
        List<UserInfo> list = userInfoService.list(queryWrapper);
        return R.ok(list);
    }

    /**
     * feign-根据词条查询用户信息
     *
     * @param keyword
     * @return
     */
    @PostMapping("/findUserByDestName")
    R<List<UserInfoDTO>> findUserByDestName(@RequestParam String keyword) {

        QueryWrapper<UserInfo> queryWrapper = new QueryWrapper<>();
        queryWrapper.like("city", keyword);
        queryWrapper.like("info", keyword);

        List<UserInfo> userInfos = userInfoService.list(queryWrapper);

        ArrayList<UserInfoDTO> userInfoDTOS = new ArrayList<>();

        for (UserInfo userInfo : userInfos) {
            UserInfoDTO userInfoDTO = new UserInfoDTO();
            BeanUtils.copyProperties(userInfo, userInfoDTO);
            userInfoDTOS.add(userInfoDTO);
        }

        return R.ok(userInfoDTOS);
    }

    /**
     * feign 根据id 获取用户信息
     */
    @PostMapping("/getUserById")
    public R<UserInfoDTO> getUserById(@RequestParam Long id) {
        UserInfo userInfo = userInfoService.getById(id);

        //封装数据
        UserInfoDTO userInfoDTO = new UserInfoDTO();
        BeanUtils.copyProperties(userInfo, userInfoDTO);

        return R.ok(userInfoDTO);
    }

}
