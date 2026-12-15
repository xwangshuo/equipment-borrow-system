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
 * 借用审批流水：一次审批一行，不覆盖历史。
 */
@Data
@TableName("eq_apply_approval")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class EqApplyApproval implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String applyId;
    private Integer step;
    private String approverId;
    private String approverName;
    private String decision;
    private String remark;
    private Date decidedAt;
}
