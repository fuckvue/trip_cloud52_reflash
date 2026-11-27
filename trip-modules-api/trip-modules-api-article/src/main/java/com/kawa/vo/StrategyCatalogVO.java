package com.kawa.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

@Getter
@Setter
@ToString
public class StrategyCatalogVO implements Serializable {


    private Long id;

    /**
     * 主题姓名
     */
    private String name;
    /**
     * 主题状态 0 正常 1禁用
     */
    private Integer state;
    /**
     * 排序字段
     */
    private Integer seq;

    /**
     * 地区id
     */
    private Long destId;

    /**
     * 地区名称
     */
    private String destName;
}
