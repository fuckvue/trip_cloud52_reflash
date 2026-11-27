package com.kawa.feign;

import com.kawa.dto.DestinationDto;
import com.kawa.dto.StrategyDto;
import com.kawa.dto.TravelDto;
import com.kawa.qo.QueryObject;
import com.kawa.utils.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Component
@FeignClient("trip-article")
public interface ArticleFeignService {

    //分页查询游记信息
    //http://localhost:8080/es/travelSearchList
    @PostMapping("/es/travelSearchList")
    R<List<Object>> travelSearchList(@RequestBody QueryObject queryObject);

    //分页查询攻略信息
    @PostMapping("/es/strategySearchList")
    R<List<Object>> strategySearchList(@RequestBody QueryObject queryObject);

    //分页查询目的地
    @PostMapping("/es/destinationSearchList")
    R<List<Object>> destinationSearchList(@RequestBody QueryObject queryObject);

    //根据攻略id查询攻略信息
    //http://localhost:8080/strategies/getById
    @GetMapping("/strategies/getById")
    R<StrategyDto> getStrategyById(@RequestParam String id);

    //feign-根据游记id查询攻略游记
    //http://localhost:8080/travels/getTravelById
    @PostMapping("/travels/getTravelById")
    R<TravelDto> getTravelById(@RequestParam String id);

    //feign-根据地点名查询地点信息
    //http://localhost:8080/destinations/getDestByName
    @PostMapping("/destinations/getDestByName")
        R<DestinationDto> getDestByName(@RequestParam String keyword);

    //feign-根据地点名查询攻略列表信息
    //http://localhost:8080/strategies/findStrategyByDestName
    @PostMapping("/strategies/findStrategyByDestName")
    R<List<StrategyDto>> findStrategyByDestName(@RequestParam String keyword);

    //feign-根据地名查询游记列表
    @PostMapping("/travels/findTravelByDestName")
    //http://localhost:8080/travels/findTravelByDestName
    R<List<TravelDto>> findTravelByDestName(@RequestParam String keyword);


    //feign-根据地名查询目的地列表
    //http://localhost:8080/destinations/getDestinationById
    @PostMapping("/destinations/getDestinationById")
    R<DestinationDto> getDestinationById(@RequestParam String id);

}
