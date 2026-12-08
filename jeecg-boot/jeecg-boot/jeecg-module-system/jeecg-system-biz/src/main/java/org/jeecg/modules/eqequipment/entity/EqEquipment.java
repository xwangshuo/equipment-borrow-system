package org.jeecg.modules.eqequipment.entity;

import java.io.Serializable;
import java.util.Date;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import org.jeecgframework.poi.excel.annotation.Excel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @Description: eq_equipment
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Data
@TableName("eq_equipment")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description="eq_equipment")
public class EqEquipment implements Serializable {
    private static final long serialVersionUID = 1L;

	/**主键*/
	@TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
	/**设备编号*/
	@Excel(name = "设备编号", width = 15)
    @Schema(description = "设备编号")
    private java.lang.String equipmentCode;
	/**设备名称*/
	@Excel(name = "设备名称", width = 15)
    @Schema(description = "设备名称")
    private java.lang.String equipmentName;
	/**所属分类*/
	@Excel(name = "所属分类", width = 15)
    @Schema(description = "所属分类")
    private java.lang.String categoryId;
	/**型号*/
	@Excel(name = "型号", width = 15)
    @Schema(description = "型号")
    private java.lang.String model;
	/**规格*/
	@Excel(name = "规格", width = 15)
    @Schema(description = "规格")
    private java.lang.String spec;
	/**存放位置*/
	@Excel(name = "存放位置", width = 15)
    @Schema(description = "存放位置")
    private java.lang.String location;
	/**总数量*/
	@Excel(name = "总数量", width = 15)
    @Schema(description = "总数量")
    private java.lang.Integer totalNum;
	/**可借数量*/
	@Excel(name = "可借数量", width = 15)
    @Schema(description = "可借数量")
    private java.lang.Integer availableNum;
	/**状态(字典 equipment_status)*/
	@Excel(name = "状态(字典 equipment_status)", width = 15)
    @Schema(description = "状态(字典 equipment_status)")
    private java.lang.String status;
	/**购置日期*/
	@Excel(name = "购置日期", width = 15, format = "yyyy-MM-dd")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern="yyyy-MM-dd")
    @Schema(description = "购置日期")
    private java.util.Date purchaseDate;
	/**保管人*/
	@Excel(name = "保管人", width = 15)
    @Schema(description = "保管人")
    private java.lang.String keeper;
	/**设备图片*/
	@Excel(name = "设备图片", width = 15)
    @Schema(description = "设备图片")
    private java.lang.String imageUrl;
	/**备注*/
	@Excel(name = "备注", width = 15)
    @Schema(description = "备注")
    private java.lang.String remark;
	/**创建人*/
    @Schema(description = "创建人")
    private java.lang.String createBy;
	/**创建时间*/
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private java.util.Date createTime;
	/**更新人*/
    @Schema(description = "更新人")
    private java.lang.String updateBy;
	/**更新时间*/
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private java.util.Date updateTime;
	/**所属部门*/
    @Schema(description = "所属部门")
    private java.lang.String sysOrgCode;
	/**删除标记*/
	@Excel(name = "删除标记", width = 15)
    @Schema(description = "删除标记")
    @TableLogic
    private java.lang.Integer delFlag;
}
