package org.jeecg.modules.eqbooking.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * @Description: 场地预约申请
 * 状态：0待审核 1已通过 2已驳回 3使用中 4已完成 5已取消 6已爽约
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_booking")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_booking")
public class EqBooking implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**预约单号*/
    @Excel(name = "预约单号", width = 18)
    @Schema(description = "预约单号")
    private java.lang.String bookingNo;
    /**场地ID*/
    @Schema(description = "场地ID")
    private java.lang.String roomId;
    /**场地名称(冗余)*/
    @Excel(name = "场地名称", width = 20)
    @Schema(description = "场地名称(冗余)")
    private java.lang.String roomName;
    /**申请人ID*/
    @Schema(description = "申请人ID")
    private java.lang.String applicantId;
    /**申请人姓名*/
    @Excel(name = "申请人", width = 12)
    @Schema(description = "申请人姓名")
    private java.lang.String applicantName;
    /**预约日期*/
    @Excel(name = "预约日期", width = 12, format = "yyyy-MM-dd")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "预约日期")
    private java.util.Date bookingDate;
    /**开始时间*/
    @Excel(name = "开始时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "开始时间")
    private java.util.Date startTime;
    /**结束时间*/
    @Excel(name = "结束时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "结束时间")
    private java.util.Date endTime;
    /**使用人数*/
    @Excel(name = "使用人数", width = 10)
    @Schema(description = "使用人数")
    private java.lang.Integer numPeople;
    /**用途说明*/
    @Excel(name = "用途说明", width = 30)
    @Schema(description = "用途说明")
    private java.lang.String purpose;
    /**状态*/
    @Excel(name = "状态", width = 12, replace = {"待审核_0", "已通过_1", "已驳回_2", "使用中_3", "已完成_4", "已取消_5", "已爽约_6"})
    @Schema(description = "状态(0待审核 1已通过 2已驳回 3使用中 4已完成 5已取消 6已爽约)")
    private java.lang.String status;
    /**审核人*/
    @Excel(name = "审核人", width = 12)
    @Schema(description = "审核人")
    private java.lang.String approver;
    /**审核时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "审核时间")
    private java.util.Date approveTime;
    /**审核意见*/
    @Excel(name = "审核意见", width = 30)
    @Schema(description = "审核意见")
    private java.lang.String approveRemark;
    /**签到时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "签到时间")
    private java.util.Date checkinTime;
    /**实际结束时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "实际结束时间")
    private java.util.Date actualEndTime;
    /**创建人*/
    @Schema(description = "创建人")
    private java.lang.String createBy;
    /**创建时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private java.util.Date createTime;
    /**更新人*/
    @Schema(description = "更新人")
    private java.lang.String updateBy;
    /**更新时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private java.util.Date updateTime;
    /**所属部门*/
    @Schema(description = "所属部门")
    private java.lang.String sysOrgCode;
    /**删除标记*/
    @TableLogic
    @Schema(description = "删除标记")
    private java.lang.Integer delFlag;

    /** 场地地址（列表展示用，不落库） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    @Schema(description = "场地地址")
    private java.lang.String roomLocation;

    /** 场地容量（列表展示用，不落库） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    @Schema(description = "场地容量")
    private java.lang.Integer roomCapacity;
}
