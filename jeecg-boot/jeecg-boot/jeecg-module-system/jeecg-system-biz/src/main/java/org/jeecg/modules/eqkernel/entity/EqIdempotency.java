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
 * 接口幂等键：同一用户 + 同一接口 + 同一 Key 只处理一次。
 */
@Data
@TableName("eq_idempotency")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqIdempotency implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.INPUT)
    private String idempotencyKey;
    private String requestHash;
    private String responseJson;
    private String status;
    private Date expiresAt;
    private Date createdAt;
    private Date updatedAt;
}
