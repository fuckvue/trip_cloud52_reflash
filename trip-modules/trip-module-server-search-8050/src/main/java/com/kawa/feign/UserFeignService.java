package com.kawa.feign;

import com.kawa.dto.UserInfoDTO;
import com.kawa.utils.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Component
@FeignClient("trip-user")
public interface UserFeignService {

    /**
     * 分页查询 所有的用户信息
     * http://localhost:8080/user/getAllUser
     */
    @PostMapping("/user/getAllUser")
    R<List<Object>> findList(@RequestParam("current") Integer current, @RequestParam("size") Integer size);


    //feign- 根据用户id查询用户信息
    //http://localhost:8080/user/getUserById
    @PostMapping("/user/getUserById")
    R<UserInfoDTO> getUserById(@RequestParam Long id);

    //feign- 根据目的地名称查询用户信息
    //http://localhost:8080/user/findUserByDestName
    @PostMapping("/user/findUserByDestName")
    R<List<UserInfoDTO>> findUserByDestName(@RequestParam String keyword);
}


