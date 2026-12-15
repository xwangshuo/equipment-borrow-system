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
 * 发件箱：业务事务内只写事件，异步投递通知/外部副作用。
 */
@Data
@TableName("eq_domain_event")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqDomainEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String eventType;
    private String aggregateType;
    private String aggregateId;
    private String payloadJson;
    private String status;
    private Integer retryCount;
    private Date nextRetryAt;
    private Date createdAt;
    private Date updatedAt;
    private Date publishedAt;
    private String lastError;
}
