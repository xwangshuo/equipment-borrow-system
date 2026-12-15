package org.jeecg.modules.eqkernel.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 时间账：一条预约在时间轴上的占位记录。
 * 只描述"某个资源在这段时间被占住"，不替代业务单据。
 */
@Data
@TableName("eq_reservation")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqReservation implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String HELD = "HELD";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String ACTIVE = "ACTIVE";
    public static final String RELEASED = "RELEASED";

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String resourceType;
    private String resourceId;
    private String bookingId;
    private Date startTime;
    private Date endTime;
    private Integer qty;
    private String state;
    private Date createTime;
    private Date updateTime;
}
