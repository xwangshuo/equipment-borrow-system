package org.jeecg.modules.eqnotice.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @Description: 通知已读明细（全员公告按人记录，才能统计已读率）
 * @Author: jeecg-boot
 * @Date:   2026-12-10
 * @Version: V1.0
 */
@Data
@TableName("eq_notice_read")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "通知已读明细")
public class EqNoticeRead implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;

    @Schema(description = "通知ID")
    private java.lang.String noticeId;

    @Schema(description = "阅读人ID")
    private java.lang.String userId;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "阅读时间")
    private java.util.Date readTime;
}
