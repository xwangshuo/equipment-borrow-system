package org.jeecg.modules.eqrecord.entity;

import java.io.Serializable;
import java.io.UnsupportedEncodingException;
import java.util.Date;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableLogic;
import org.jeecg.common.constant.ProvinceCityArea;
import org.jeecg.common.util.SpringContextUtils;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.jeecg.common.aspect.annotation.Dict;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @Description: eq_record
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Data
@TableName("eq_record")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description="eq_record")
public class EqRecord implements Serializable {
    private static final long serialVersionUID = 1L;

	/**主键*/
	@TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
	/**申请ID*/
	@Excel(name = "申请ID", width = 15)
    @Schema(description = "申请ID")
    private java.lang.String applyId;
	/**设备ID*/
	@Excel(name = "设备ID", width = 15)
    @Schema(description = "设备ID")
    private java.lang.String equipmentId;
	/**实际借出时间*/
	@Excel(name = "实际借出时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "实际借出时间")
    private java.util.Date borrowTime;
	/**实际归还时间*/
	@Excel(name = "实际归还时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "实际归还时间")
    private java.util.Date returnTime;
	/**是否超期(0否 1是)*/
	@Excel(name = "是否超期(0否 1是)", width = 15)
    @Schema(description = "是否超期(0否 1是)")
    private java.lang.String isOverdue;
	/**损坏说明*/
	@Excel(name = "损坏说明", width = 15)
    @Schema(description = "损坏说明")
    private java.lang.String damageDesc;
	/**经办人*/
	@Excel(name = "经办人", width = 15)
    @Schema(description = "经办人")
    private java.lang.String operator;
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
