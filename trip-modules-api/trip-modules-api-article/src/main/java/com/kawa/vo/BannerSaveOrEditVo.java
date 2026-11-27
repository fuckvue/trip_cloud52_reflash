package com.kawa.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BannerSaveOrEditVo {

    public static final int STATE_NORMAL = 0;   //正常
    public static final int STATE_DISABLE = 1;  //禁用

    public static final int TYPE_TRAVEL = 1;  //游记
    public static final int TYPE_STRATEGY = 2;  //攻略

    //轮播图id
    private Long id;
    //图片封面
    private String coverUrl;
    //轮播图标题
    private String title;
    //轮播图子标题
    private String subtitle;
    //状态 0 正常 1 禁用
    private Integer state;
    //排序
    private Integer seq;
    //引用id 关联文章id
    private Long refid;
    //类型
    private Integer type;

}
