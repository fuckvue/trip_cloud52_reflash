package com.kawa.vo;

import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 用户端 旅游攻略 海外 海内 热门 主题 推荐排行 VO对象
 */
@Getter
@Setter
public class TravelAddOrEditVO {

    public static final int STATE_NORMAL = 0;  //草稿
    public static final int STATE_WAITING = 1;  //待发布(待审核)
    public static final int STATE_RELEASE = 2;  //审核通过
    public static final int STATE_REJECT = 3;  //拒绝

    public static final int ISPUBLIC_NO = 0;
    public static final int ISPUBLIC_YES = 1;

    //id
    private Long id;
    //目的地id
    private Long destId;
    //游记状态
    private Integer state;
    //标题
    private String title;
    //封面
    private String coverUrl;
    //旅游时间
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date travelTime;
    //和谁旅游
    private Integer person;
    //是否发布
    private Integer ispublic = ISPUBLIC_NO;
    //旅游天数
    private Integer day;
    //人均消费
    private Integer avgConsume;
    //概要
    private String summary;
    //游记内容
    private String content;

}
