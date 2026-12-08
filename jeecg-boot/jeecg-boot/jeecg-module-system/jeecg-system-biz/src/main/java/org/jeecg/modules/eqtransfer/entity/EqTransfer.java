package org.jeecg.modules.eqtransfer.entity;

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
 * @Description: 资产调拨单
 * 状态：0待审批 1已通过 2已驳回 3已完成
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_transfer")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_transfer")
public class EqTransfer implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**调拨单号*/
    @Excel(name = "调拨单号", width = 18)
    @Schema(description = "调拨单号")
    private java.lang.String transferNo;
    /**设备ID*/
    @Schema(description = "设备ID")
    private java.lang.String equipmentId;
    /**设备名称(冗余)*/
    @Excel(name = "设备名称", width = 20)
    @Schema(description = "设备名称(冗余)")
    private java.lang.String equipmentName;
    /**调拨数量*/
    @Excel(name = "调拨数量", width = 10)
    @Schema(description = "调拨数量")
    private java.lang.Integer num;
    /**调出位置*/
    @Excel(name = "调出位置", width = 20)
    @Schema(description = "调出位置")
    private java.lang.String fromLocation;
    /**调入位置*/
    @Excel(name = "调入位置", width = 20)
    @Schema(description = "调入位置")
    private java.lang.String toLocation;
    /**调出部门*/
    @Excel(name = "调出部门", width = 15)
    @Schema(description = "调出部门")
    private java.lang.String fromDept;
    /**调入部门*/
    @Excel(name = "调入部门", width = 15)
    @Schema(description = "调入部门")
    private java.lang.String toDept;
    /**调拨原因*/
    @Excel(name = "调拨原因", width = 30)
    @Schema(description = "调拨原因")
    private java.lang.String reason;
    /**状态*/
    @Excel(name = "状态", width = 12, replace = {"待审批_0", "已通过_1", "已驳回_2", "已完成_3"})
    @Schema(description = "状态(0待审批 1已通过 2已驳回 3已完成)")
    private java.lang.String status;
    /**审批人*/
    @Excel(name = "审批人", width = 12)
    @Schema(description = "审批人")
    private java.lang.String approver;
    /**审批时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "审批时间")
    private java.util.Date approveTime;
    /**审批意见*/
    @Excel(name = "审批意见", width = 30)
    @Schema(description = "审批意见")
    private java.lang.String approveRemark;
    /**经办人*/
    @Excel(name = "经办人", width = 12)
    @Schema(description = "经办人")
    private java.lang.String operator;
    /**完成时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "完成时间")
    private java.util.Date finishTime;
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
}
