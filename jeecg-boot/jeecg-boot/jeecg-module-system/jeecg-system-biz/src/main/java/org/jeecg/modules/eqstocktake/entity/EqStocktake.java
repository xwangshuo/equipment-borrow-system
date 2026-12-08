package org.jeecg.modules.eqstocktake.entity;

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
 * @Description: 盘点任务
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_stocktake")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_stocktake")
public class EqStocktake implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**盘点单号*/
    @Excel(name = "盘点单号", width = 18)
    @Schema(description = "盘点单号")
    private java.lang.String stocktakeNo;
    /**盘点名称*/
    @Excel(name = "盘点名称", width = 30)
    @Schema(description = "盘点名称")
    private java.lang.String stocktakeName;
    /**范围(1全部资产 2按分类 3按位置)*/
    @Excel(name = "范围", width = 12, replace = {"全部资产_1", "按分类_2", "按位置_3"})
    @Schema(description = "范围(1全部资产 2按分类 3按位置)")
    private java.lang.String scope;
    /**范围取值*/
    @Excel(name = "范围取值", width = 20)
    @Schema(description = "范围取值(分类名/位置)")
    private java.lang.String scopeValue;
    /**计划盘点日期*/
    @Excel(name = "计划日期", width = 12, format = "yyyy-MM-dd")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "计划盘点日期")
    private java.util.Date planDate;
    /**状态(0进行中 1已完成)*/
    @Excel(name = "状态", width = 10, replace = {"进行中_0", "已完成_1"})
    @Schema(description = "状态(0进行中 1已完成)")
    private java.lang.String status;
    /**盘点条目数*/
    @Excel(name = "条目数", width = 10)
    @Schema(description = "盘点条目数")
    private java.lang.Integer totalCount;
    /**正常数*/
    @Excel(name = "正常数", width = 10)
    @Schema(description = "正常数")
    private java.lang.Integer normalCount;
    /**盘盈数*/
    @Excel(name = "盘盈数", width = 10)
    @Schema(description = "盘盈数")
    private java.lang.Integer profitCount;
    /**盘亏数*/
    @Excel(name = "盘亏数", width = 10)
    @Schema(description = "盘亏数")
    private java.lang.Integer lossCount;
    /**盘点人*/
    @Excel(name = "盘点人", width = 12)
    @Schema(description = "盘点人")
    private java.lang.String operator;
    /**完成时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "完成时间")
    private java.util.Date finishTime;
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

    /** 已盘条目数（列表展示用，不落库） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    @Schema(description = "已盘条目数")
    private java.lang.Integer checkedCount;
}
