package com.kawa.vo;


import com.kawa.dto.DestinationDto;
import com.kawa.dto.StrategyDto;
import com.kawa.dto.TravelDto;
import com.kawa.dto.UserInfoDTO;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;


/**
 * 搜索统一结果集对象
 */
@Getter
@Setter
public class SearchResult {

    //目的地集合
    private List<DestinationDto> dests = new ArrayList<>();
    //攻略集合
    private List<StrategyDto> strategies = new ArrayList<>();
    //游记集合
    private List<TravelDto> travels = new ArrayList<>();
    //用户集合
    private List<UserInfoDTO> users = new ArrayList<>();
    //总数
    private Long total = 0L;


}
