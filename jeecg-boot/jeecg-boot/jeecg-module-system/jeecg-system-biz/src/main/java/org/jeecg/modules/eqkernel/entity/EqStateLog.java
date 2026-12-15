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
 * 状态转换日志：每次状态变化追加一行，用于回放与审计。
 */
@Data
@TableName("eq_state_log")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqStateLog implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String entityType;
    private String entityId;
    private String fromState;
    private String event;
    private String toState;
    private String actorId;
    private String traceId;
    private Date createdAt;
}
