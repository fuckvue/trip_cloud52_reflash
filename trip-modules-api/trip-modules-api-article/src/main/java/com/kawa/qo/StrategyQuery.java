package com.kawa.qo;

import lombok.Getter;
import lombok.Setter;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

@Getter
@Setter
public class StrategyQuery extends QueryObject {

    public static final String ORDER_BY_VIEWNUM = "viewnum";
    public static final String ORDER_BY_CREATE_TIME = "create_time";

    private static final List<String> ORDER_BY_COLUMNS = Arrays.asList("viewnum", "create_time");


    private Long themeId;
    private Long destId;
    private Long refid;
    //类型 1国内攻略 2国外攻略 3主题攻略
    private Integer type;
    private String orderBy;

    public void setOrderBy(String orderBy) {
        if (!StringUtils.isEmpty(orderBy) && ORDER_BY_COLUMNS.contains(orderBy)) {
            this.orderBy = orderBy;
        }
    }
}
