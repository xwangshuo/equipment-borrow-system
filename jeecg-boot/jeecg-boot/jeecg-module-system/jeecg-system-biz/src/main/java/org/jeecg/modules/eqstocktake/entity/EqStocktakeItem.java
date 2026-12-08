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
 * @Description: 盘点明细
 * 结果：0未盘 1正常 2盘盈 3盘亏
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_stocktake_item")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_stocktake_item")
public class EqStocktakeItem implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**盘点任务ID*/
    @Schema(description = "盘点任务ID")
    private java.lang.String stocktakeId;
    /**设备ID*/
    @Schema(description = "设备ID")
    private java.lang.String equipmentId;
    /**设备名称*/
    @Excel(name = "设备名称", width = 20)
    @Schema(description = "设备名称")
    private java.lang.String equipmentName;
    /**存放位置*/
    @Excel(name = "存放位置", width = 20)
    @Schema(description = "存放位置")
    private java.lang.String location;
    /**账面数量*/
    @Excel(name = "账面数量", width = 10)
    @Schema(description = "账面数量")
    private java.lang.Integer bookNum;
    /**实盘数量*/
    @Excel(name = "实盘数量", width = 10)
    @Schema(description = "实盘数量")
    private java.lang.Integer actualNum;
    /**差异数量*/
    @Excel(name = "差异数量", width = 10)
    @Schema(description = "差异数量")
    private java.lang.Integer diffNum;
    /**结果*/
    @Excel(name = "结果", width = 10, replace = {"未盘_0", "正常_1", "盘盈_2", "盘亏_3"})
    @Schema(description = "结果(0未盘 1正常 2盘盈 3盘亏)")
    private java.lang.String result;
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
}
