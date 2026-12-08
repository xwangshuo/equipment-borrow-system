package org.jeecg.modules.eqroom.entity;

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
 * @Description: 场地台账（实验室 / 机房 / 会议室 / 研讨室）
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Data
@TableName("eq_room")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "eq_room")
public class EqRoom implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**场地编号*/
    @Excel(name = "场地编号", width = 15)
    @Schema(description = "场地编号")
    private java.lang.String roomCode;
    /**场地名称*/
    @Excel(name = "场地名称", width = 20)
    @Schema(description = "场地名称")
    private java.lang.String roomName;
    /**类型(1实验室 2机房 3会议室 4研讨室)*/
    @Excel(name = "场地类型", width = 12, replace = {"实验室_1", "机房_2", "会议室_3", "研讨室_4"})
    @Schema(description = "类型(1实验室 2机房 3会议室 4研讨室)")
    private java.lang.String roomType;
    /**所在楼栋*/
    @Excel(name = "所在楼栋", width = 15)
    @Schema(description = "所在楼栋")
    private java.lang.String building;
    /**楼层*/
    @Excel(name = "楼层", width = 10)
    @Schema(description = "楼层")
    private java.lang.String floorNo;
    /**容纳人数*/
    @Excel(name = "容纳人数", width = 10)
    @Schema(description = "容纳人数")
    private java.lang.Integer capacity;
    /**开放开始时间*/
    @Excel(name = "开放开始", width = 10)
    @Schema(description = "开放开始时间")
    private java.lang.String openStart;
    /**开放结束时间*/
    @Excel(name = "开放结束", width = 10)
    @Schema(description = "开放结束时间")
    private java.lang.String openEnd;
    /**状态(1开放 2停用 3维护中)*/
    @Excel(name = "状态", width = 12, replace = {"开放_1", "停用_2", "维护中_3"})
    @Schema(description = "状态(1开放 2停用 3维护中)")
    private java.lang.String status;
    /**负责人*/
    @Excel(name = "负责人", width = 12)
    @Schema(description = "负责人")
    private java.lang.String manager;
    /**负责人电话*/
    @Excel(name = "负责人电话", width = 15)
    @Schema(description = "负责人电话")
    private java.lang.String managerPhone;
    /**配套设施说明*/
    @Excel(name = "配套设施", width = 30)
    @Schema(description = "配套设施说明")
    private java.lang.String facilityDesc;
    /**场地图片*/
    @Schema(description = "场地图片")
    private java.lang.String imageUrl;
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

    /** 当天已被预约的时段数（仅列表展示用，不落库） */
    @TableField(exist = false)
    @Schema(description = "今日预约数")
    private java.lang.Integer todayBookingCount;
}
