package org.jeecg.modules.eqapply.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.eqapply.entity.EqApply;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_apply
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V2.0
 */
public interface EqApplyMapper extends BaseMapper<EqApply> {

    /**
     * 统计同一设备在重叠时段内已占用的台数（已通过、已借出、已超期、待二级审批）
     */
    Integer sumOccupied(@Param("equipmentId") String equipmentId,
                        @Param("startTime") Date startTime,
                        @Param("endTime") Date endTime,
                        @Param("excludeId") String excludeId);

    /**
     * 设备当前在借台数（已借出、已超期）
     */
    Integer countOnLoan(@Param("equipmentId") String equipmentId);

    /**
     * 设备尚未结束的单据数（待审批、已通过、已借出、已超期、待二级审批）
     */
    Integer countActiveByEquipment(@Param("equipmentId") String equipmentId);

    /**
     * 设备尚未结束的单号，删除拦截时提示用
     */
    List<String> selectActiveApplyNos(@Param("equipmentId") String equipmentId);

    /**
     * 状态 CAS，返回 0 表示状态已被其他请求改变
     */
    int casStatus(@Param("id") String id,
                  @Param("from") String from,
                  @Param("to") String to,
                  @Param("operator") String operator);

    /**
     * 一级审批：写入审批人并记录一级审批人信息
     */
    int reviewFirst(@Param("id") String id,
                    @Param("fromStatus") String fromStatus,
                    @Param("toStatus") String toStatus,
                    @Param("approver") String approver,
                    @Param("approverId") String approverId,
                    @Param("approveTime") Date approveTime,
                    @Param("remark") String remark,
                    @Param("operator") String operator);

    /**
     * 二级审批：保留一级审批人信息，只更新末次审批人与状态
     */
    int reviewNext(@Param("id") String id,
                   @Param("fromStatus") String fromStatus,
                   @Param("toStatus") String toStatus,
                   @Param("approver") String approver,
                   @Param("approveTime") Date approveTime,
                   @Param("remark") String remark,
                   @Param("operator") String operator);

    /**
     * 续借：按当前状态做条件更新，返回 0 表示状态已被其他请求改变（并发取消/归还）
     */
    int renewEndTime(@Param("id") String id,
                     @Param("fromStatus") String fromStatus,
                     @Param("endTime") Date endTime,
                     @Param("operator") String operator);

    /**
     * 批量把已借出且已过结束时间的申请置为超期
     */
    int markOverdueBatch(@Param("now") Date now);

    /**
     * 查询用户绑定的角色编码，用于读取 eq_role_rule 中的借用天数规则
     */
    List<String> selectRoleCodes(@Param("userId") String userId);

}
