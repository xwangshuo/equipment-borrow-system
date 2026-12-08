package org.jeecg.modules.eqconsumerecord.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * @Description: 耗材领用记录
 * 状态：0待发放 1已发放 2已驳回 3已退回
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_consume_record")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_consume_record")
public class EqConsumeRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**领用单号*/
    @Excel(name = "领用单号", width = 18)
    @Schema(description = "领用单号")
    private java.lang.String recordNo;
    /**耗材ID*/
    @Schema(description = "耗材ID")
    private java.lang.String consumableId;
    /**耗材名称(冗余)*/
    @Excel(name = "耗材名称", width = 20)
    @Schema(description = "耗材名称(冗余)")
    private java.lang.String consumableName;
    /**领用人ID*/
    @Schema(description = "领用人ID")
    private java.lang.String applicantId;
    /**领用人姓名*/
    @Excel(name = "领用人", width = 12)
    @Schema(description = "领用人姓名")
    private java.lang.String applicantName;
    /**领用数量*/
    @Excel(name = "领用数量", width = 10)
    @Schema(description = "领用数量")
    private java.lang.Integer num;
    /**用途说明*/
    @Excel(name = "用途说明", width = 30)
    @Schema(description = "用途说明")
    private java.lang.String purpose;
    /**状态*/
    @Excel(name = "状态", width = 12, replace = {"待发放_0", "已发放_1", "已驳回_2", "已退回_3"})
    @Schema(description = "状态(0待发放 1已发放 2已驳回 3已退回)")
    private java.lang.String status;
    /**发放人*/
    @Excel(name = "发放人", width = 12)
    @Schema(description = "发放人")
    private java.lang.String issuer;
    /**发放时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "发放时间")
    private java.util.Date issueTime;
    /**备注*/
    @Excel(name = "备注", width = 20)
    @Schema(description = "备注")
    private java.lang.String remark;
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

    /** 耗材单位（列表展示用，不落库） */
    @TableField(exist = false)
    @Schema(description = "耗材单位")
    private java.lang.String unit;

    /** 库存余量（列表展示用，不落库） */
    @TableField(exist = false)
    @Schema(description = "库存余量")
    private java.lang.Integer stockLeft;
}
