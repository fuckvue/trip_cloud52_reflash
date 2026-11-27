package com.kawa.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 用户端 旅游攻略 海外 海内 热门 主题 推荐排行 VO对象
 */
@Getter
@Setter
public class StrategyCondition {


    public static final int ABROAD_NO = 0;  //国内
    public static final int ABROAD_YES = 1;  //国外

    public static final String CHINA_CONDITION = "chinaCondition";  //国内攻略分类
    public static final String ABROAD_CONDITION = "abroadCondition";  //国外攻略分类
    public static final String THEME_CONDITION = "themeCondition";  //主题攻略分类


    private Long refid;
    private String name;
    private Long total;
}
