package com.kawa.feign;

import com.kawa.entity.Strategy;
import com.kawa.utils.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@Component
@FeignClient("trip-article")
public interface StrategyFeignService {


    //http://localhost:8080/strategies/batchUpdateStrategyByIds

    /**
     * 通过攻略对象集合 批量更新或者添加
     *
     * @param strategyList
     * @return
     */
    @PostMapping("/strategies/batchUpdateStrategyByIds")
    public R<Boolean> batchUpdateStrategyByIds(@RequestBody List<Strategy> strategyList);

}
