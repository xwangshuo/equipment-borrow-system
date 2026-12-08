package org.jeecg.modules.eqconsumable.entity;

import java.io.Serializable;
import java.math.BigDecimal;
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
 * @Description: 耗材台账（低值易耗品，领用不归还）
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_consumable")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_consumable")
public class EqConsumable implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**耗材编号*/
    @Excel(name = "耗材编号", width = 15)
    @Schema(description = "耗材编号")
    private java.lang.String consumableCode;
    /**耗材名称*/
    @Excel(name = "耗材名称", width = 20)
    @Schema(description = "耗材名称")
    private java.lang.String consumableName;
    /**耗材分类*/
    @Excel(name = "耗材分类", width = 15)
    @Schema(description = "耗材分类")
    private java.lang.String category;
    /**规格*/
    @Excel(name = "规格", width = 20)
    @Schema(description = "规格")
    private java.lang.String spec;
    /**计量单位*/
    @Excel(name = "单位", width = 8)
    @Schema(description = "计量单位")
    private java.lang.String unit;
    /**库存总量*/
    @Excel(name = "库存总量", width = 10)
    @Schema(description = "库存总量")
    private java.lang.Integer totalNum;
    /**可用数量*/
    @Excel(name = "可用数量", width = 10)
    @Schema(description = "可用数量")
    private java.lang.Integer availableNum;
    /**库存预警阈值*/
    @Excel(name = "预警阈值", width = 10)
    @Schema(description = "库存预警阈值")
    private java.lang.Integer warnThreshold;
    /**存放位置*/
    @Excel(name = "存放位置", width = 20)
    @Schema(description = "存放位置")
    private java.lang.String location;
    /**供应商*/
    @Excel(name = "供应商", width = 20)
    @Schema(description = "供应商")
    private java.lang.String supplier;
    /**参考单价*/
    @Excel(name = "参考单价", width = 10)
    @Schema(description = "参考单价")
    private java.math.BigDecimal price;
    /**状态(1正常 2停用)*/
    @Excel(name = "状态", width = 10, replace = {"正常_1", "停用_2"})
    @Schema(description = "状态(1正常 2停用)")
    private java.lang.String status;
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

    /** 是否低库存（列表展示用，不落库） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    @Schema(description = "是否低库存")
    private java.lang.Boolean lowStock;
}
