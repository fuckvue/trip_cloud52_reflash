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
public interface UserInfoFeignService {


    /**
     * 根据用户id查询用户信息
     */
    @PostMapping("/user/getById")
    R<UserInfoDTO> getById(@RequestParam Long id);


    /**
     * 根据用户ids查询用户信息
     */
    @PostMapping("/user/batchGetByIds")
    public R<List<UserInfoDTO>> batchGetByIds(@RequestParam List<Long> ids);
}
