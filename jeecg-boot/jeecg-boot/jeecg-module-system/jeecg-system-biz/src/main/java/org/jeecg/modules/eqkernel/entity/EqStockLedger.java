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
 * 设备库存凭证：只追加，不更新不删除。
 * totalDelta / availableDelta 分别记录总量与可借量的实际变化，便于双口径对账。
 */
@Data
@TableName("eq_stock_ledger")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqStockLedger implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String equipmentId;
    private String movementType;
    private String refType;
    private String refId;
    private Integer totalDelta;
    private Integer availableDelta;
    private Integer beforeTotal;
    private Integer afterTotal;
    private Integer beforeAvailable;
    private Integer afterAvailable;
    private String operatorId;
    private String traceId;
    private Date occurredAt;
    private String remark;
}
