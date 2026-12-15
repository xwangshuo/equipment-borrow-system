package org.jeecg.modules.eqkernel.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 业务审计日志：记录谁在何时对什么资源做了什么，前后值以 JSON 保存。
 */
@Data
@TableName("eq_audit_log")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqAuditLog implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String traceId;
    private String actorId;
    private String actorRole;
    private String action;
    private String resourceType;
    private String resourceId;
    private String beforeJson;
    private String afterJson;
    private String ip;
    private Date createdAt;
}
