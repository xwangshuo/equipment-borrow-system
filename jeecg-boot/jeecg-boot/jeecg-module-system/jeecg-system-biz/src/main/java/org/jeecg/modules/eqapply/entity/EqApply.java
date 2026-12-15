package org.jeecg.modules.eqapply.entity;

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
 * @Description: eq_apply
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Data
@TableName("eq_apply")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description="eq_apply")
public class EqApply implements Serializable {
    private static final long serialVersionUID = 1L;

	/**主键*/
	@TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
	/**申请单号*/
	@Excel(name = "申请单号", width = 15)
    @Schema(description = "申请单号")
    private java.lang.String applyNo;
	/**申请人ID*/
	@Excel(name = "申请人ID", width = 15)
    @Schema(description = "申请人ID")
    private java.lang.String applicantId;
	/**申请人姓名*/
	@Excel(name = "申请人姓名", width = 15)
    @Schema(description = "申请人姓名")
    private java.lang.String applicantName;
	/**设备ID*/
	@Excel(name = "设备ID", width = 15)
    @Schema(description = "设备ID")
    private java.lang.String equipmentId;
	/**设备名称(冗余)*/
	@Excel(name = "设备名称(冗余)", width = 15)
    @Schema(description = "设备名称(冗余)")
    private java.lang.String equipmentName;
	/**借用数量*/
	@Excel(name = "借用数量", width = 15)
    @Schema(description = "借用数量")
    private java.lang.Integer num;
	/**借用开始时间*/
	@Excel(name = "借用开始时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "借用开始时间")
    private java.util.Date startTime;
	/**借用结束时间*/
	@Excel(name = "借用结束时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "借用结束时间")
    private java.util.Date endTime;
	/**用途说明*/
	@Excel(name = "用途说明", width = 15)
    @Schema(description = "用途说明")
    private java.lang.String purpose;
	/**担保人姓名（校外人员/校友必填）*/
	@Excel(name = "担保人姓名", width = 15)
	@Schema(description = "担保人姓名（校外人员/校友必填）")
    private java.lang.String guarantorName;
	/**担保人手机号*/
	@Excel(name = "担保人手机号", width = 15)
	@Schema(description = "担保人手机号")
    private java.lang.String guarantorPhone;
	/**担保人单位/院系*/
	@Excel(name = "担保人单位", width = 20)
	@Schema(description = "担保人单位/院系")
    private java.lang.String guarantorDept;
	/**状态(0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期 6待二级审批 7已取消)*/
	@Excel(name = "状态", width = 15, replace = {"待审批_0","已通过_1","已驳回_2","已借出_3","已归还_4","已超期_5","待二级审批_6","已取消_7"})
    @Schema(description = "状态(0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期 6待二级审批 7已取消)")
    private java.lang.String status;
	/**审批人*/
	@Excel(name = "审批人", width = 15)
    @Schema(description = "审批人")
    private java.lang.String approver;
	/**审批时间*/
	@Excel(name = "审批时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "审批时间")
    private java.util.Date approveTime;
	/**审批意见*/
	@Excel(name = "审批意见", width = 30)
    @Schema(description = "审批意见")
    private java.lang.String approveRemark;
	/**审批类型(0普通 1特批)*/
	@Excel(name = "审批类型(1为特批)", width = 15, replace = {"普通_0", "特批_1"})
    @Schema(description = "审批类型(0普通 1特批)")
    private java.lang.String approveType;
	/**一级审批人姓名*/
	@Excel(name = "一级审批人", width = 15)
    @Schema(description = "一级审批人姓名")
    private java.lang.String firstApprover;
	/**一级审批人ID*/
    @Schema(description = "一级审批人ID")
    private java.lang.String firstApproverId;
	/**一级审批时间*/
	@Excel(name = "一级审批时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "一级审批时间")
    private java.util.Date firstApproveTime;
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
