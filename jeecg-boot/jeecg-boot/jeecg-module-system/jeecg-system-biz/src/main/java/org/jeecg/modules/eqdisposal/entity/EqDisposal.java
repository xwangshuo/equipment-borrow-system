package org.jeecg.modules.eqdisposal.entity;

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
 * @Description: 资产报废单
 * 状态：0待鉴定 1已批准 2已驳回 3已处置
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_disposal")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_disposal")
public class EqDisposal implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**报废单号*/
    @Excel(name = "报废单号", width = 18)
    @Schema(description = "报废单号")
    private java.lang.String disposalNo;
    /**设备ID*/
    @Schema(description = "设备ID")
    private java.lang.String equipmentId;
    /**设备名称(冗余)*/
    @Excel(name = "设备名称", width = 20)
    @Schema(description = "设备名称(冗余)")
    private java.lang.String equipmentName;
    /**报废数量*/
    @Excel(name = "报废数量", width = 10)
    @Schema(description = "报废数量")
    private java.lang.Integer num;
    /**报废原因*/
    @Excel(name = "报废原因", width = 30)
    @Schema(description = "报废原因")
    private java.lang.String reason;
    /**残值*/
    @Excel(name = "残值", width = 10)
    @Schema(description = "残值")
    private java.math.BigDecimal residualValue;
    /**处置方式(1回收 2转让 3捐赠 4留作教具)*/
    @Excel(name = "处置方式", width = 12, replace = {"回收_1", "转让_2", "捐赠_3", "留作教具_4"})
    @Schema(description = "处置方式(1回收 2转让 3捐赠 4留作教具)")
    private java.lang.String handleWay;
    /**状态*/
    @Excel(name = "状态", width = 12, replace = {"待鉴定_0", "已批准_1", "已驳回_2", "已处置_3"})
    @Schema(description = "状态(0待鉴定 1已批准 2已驳回 3已处置)")
    private java.lang.String status;
    /**鉴定人*/
    @Excel(name = "鉴定人", width = 12)
    @Schema(description = "鉴定人")
    private java.lang.String appraiser;
    /**鉴定时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "鉴定时间")
    private java.util.Date appraiseTime;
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
    /**处置完成时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "处置完成时间")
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
