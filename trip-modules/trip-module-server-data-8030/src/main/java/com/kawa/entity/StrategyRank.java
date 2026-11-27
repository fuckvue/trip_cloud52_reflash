package com.kawa.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * @TableName strategy_rank
 */
@TableName(value = "strategy_rank")
public class StrategyRank implements Serializable {


    public static final String TYPE_ABROAD_KEY = "abroadRank";  //国外
    public static final String TYPE_CHINA_KEY = "chinaRank";   //国内
    public static final String TYPE_HOT_KEY = "hotRank";     //热门

    public static final int TYPE_ABROAD = 1;  //国外
    public static final int TYPE_CHINA = 2;   //国内
    public static final int TYPE_HOT = 3;     //热门

    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     *
     */
    @TableField(value = "dest_id")
    private Long destId;

    /**
     *
     */
    @TableField(value = "dest_name")
    private String destName;

    /**
     *
     */
    @TableField(value = "strategy_id")
    private Long strategyId;

    /**
     *
     */
    @TableField(value = "strategy_title")
    private String strategyTitle;

    /**
     *
     */
    @TableField(value = "type")
    private Integer type;

    /**
     *
     */
    @TableField(value = "statis_time")
    private Date statisTime;

    /**
     *
     */
    @TableField(value = "statisnum")
    private Long statisnum;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;

    /**
     *
     */
    public Long getId() {
        return id;
    }

    /**
     *
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     *
     */
    public Long getDestId() {
        return destId;
    }

    /**
     *
     */
    public void setDestId(Long destId) {
        this.destId = destId;
    }

    /**
     *
     */
    public String getDestName() {
        return destName;
    }

    /**
     *
     */
    public void setDestName(String destName) {
        this.destName = destName;
    }

    /**
     *
     */
    public Long getStrategyId() {
        return strategyId;
    }

    /**
     *
     */
    public void setStrategyId(Long strategyId) {
        this.strategyId = strategyId;
    }

    /**
     *
     */
    public String getStrategyTitle() {
        return strategyTitle;
    }

    /**
     *
     */
    public void setStrategyTitle(String strategyTitle) {
        this.strategyTitle = strategyTitle;
    }

    /**
     *
     */
    public Integer getType() {
        return type;
    }

    /**
     *
     */
    public void setType(Integer type) {
        this.type = type;
    }

    /**
     *
     */
    public Date getStatisTime() {
        return statisTime;
    }

    /**
     *
     */
    public void setStatisTime(Date statisTime) {
        this.statisTime = statisTime;
    }

    /**
     *
     */
    public Long getStatisnum() {
        return statisnum;
    }

    /**
     *
     */
    public void setStatisnum(Long statisnum) {
        this.statisnum = statisnum;
    }

    @Override
    public boolean equals(Object that) {
        if (this == that) {
            return true;
        }
        if (that == null) {
            return false;
        }
        if (getClass() != that.getClass()) {
            return false;
        }
        StrategyRank other = (StrategyRank) that;
        return (this.getId() == null ? other.getId() == null : this.getId().equals(other.getId()))
                && (this.getDestId() == null ? other.getDestId() == null : this.getDestId().equals(other.getDestId()))
                && (this.getDestName() == null ? other.getDestName() == null : this.getDestName().equals(other.getDestName()))
                && (this.getStrategyId() == null ? other.getStrategyId() == null : this.getStrategyId().equals(other.getStrategyId()))
                && (this.getStrategyTitle() == null ? other.getStrategyTitle() == null : this.getStrategyTitle().equals(other.getStrategyTitle()))
                && (this.getType() == null ? other.getType() == null : this.getType().equals(other.getType()))
                && (this.getStatisTime() == null ? other.getStatisTime() == null : this.getStatisTime().equals(other.getStatisTime()))
                && (this.getStatisnum() == null ? other.getStatisnum() == null : this.getStatisnum().equals(other.getStatisnum()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getId() == null) ? 0 : getId().hashCode());
        result = prime * result + ((getDestId() == null) ? 0 : getDestId().hashCode());
        result = prime * result + ((getDestName() == null) ? 0 : getDestName().hashCode());
        result = prime * result + ((getStrategyId() == null) ? 0 : getStrategyId().hashCode());
        result = prime * result + ((getStrategyTitle() == null) ? 0 : getStrategyTitle().hashCode());
        result = prime * result + ((getType() == null) ? 0 : getType().hashCode());
        result = prime * result + ((getStatisTime() == null) ? 0 : getStatisTime().hashCode());
        result = prime * result + ((getStatisnum() == null) ? 0 : getStatisnum().hashCode());
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getSimpleName());
        sb.append(" [");
        sb.append("Hash = ").append(hashCode());
        sb.append(", id=").append(id);
        sb.append(", destId=").append(destId);
        sb.append(", destName=").append(destName);
        sb.append(", strategyId=").append(strategyId);
        sb.append(", strategyTitle=").append(strategyTitle);
        sb.append(", type=").append(type);
        sb.append(", statisTime=").append(statisTime);
        sb.append(", statisnum=").append(statisnum);
        sb.append(", serialVersionUID=").append(serialVersionUID);
        sb.append("]");
        return sb.toString();
    }
}