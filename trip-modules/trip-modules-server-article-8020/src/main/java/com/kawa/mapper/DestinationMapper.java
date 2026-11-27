package com.kawa.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kawa.entity.Destination;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Entity com.kawa.entity.Destination
 */
public interface DestinationMapper extends BaseMapper<Destination> {

    //查询热门数据
    List<Destination> hotList(@Param("rid") Long rid, @Param("ids") List<Long> ids);

}




