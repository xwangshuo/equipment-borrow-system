package org.jeecg.modules.eqapply.entity;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @Description: 设备借用角色业务规则（借用天数、二级审批、担保人）
 * @Author: jeecg-boot
 * @Date:   2026-12-06
 * @Version: V1.0
 */
@Data
@TableName("eq_role_rule")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "设备借用角色业务规则")
public class EqRoleRule implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 角色编码，与 sys_role.role_code 对应 */
    @TableId(type = IdType.INPUT)
    @Schema(description = "角色编码")
    private java.lang.String roleCode;

    /** 单次借用最长天数 */
    @Schema(description = "单次借用最长天数")
    private java.lang.Integer maxDays;

    /** 是否强制二级审批：1 是，0 否 */
    @Schema(description = "是否强制二级审批")
    private java.lang.Integer needDeptApproval;

    /** 是否需要校内担保人：1 是，0 否 */
    @Schema(description = "是否需要校内担保人")
    private java.lang.Integer needGuarantor;

    /** 是否允许续借：1 允许，0 不允许（临时借用人、校外人员默认不允许） */
    @Schema(description = "是否允许续借")
    private java.lang.Integer allowRenew;

    /** 说明 */
    @Schema(description = "说明")
    private java.lang.String remark;
}
