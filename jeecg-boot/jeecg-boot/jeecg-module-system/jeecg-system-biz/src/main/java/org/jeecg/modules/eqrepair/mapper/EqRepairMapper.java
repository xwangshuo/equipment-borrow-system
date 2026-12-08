package org.jeecg.modules.eqrepair.mapper;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqrepair.entity.EqRepair;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_repair
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
public interface EqRepairMapper extends BaseMapper<EqRepair> {

    /**
     * 统计某台设备还有多少条未验收（status 0 待维修 / 1 已完工待验收）的维修单。
     * 维修闭环判断用：只有全部验收完，设备才可以自动恢复为正常。
     */
    @Select("SELECT COUNT(*) FROM eq_repair WHERE equipment_id = #{equipmentId} AND del_flag = 0 AND status <> '2'")
    int countOpenByEquipment(@Param("equipmentId") String equipmentId);

    /**
     * 验收：只有已完工待验收(1)的单可以推进到已验收(2)，返回 0 表示状态已被其他请求改变
     */
    @Update("UPDATE eq_repair SET status = '2', update_by = #{operator}, update_time = NOW() " +
            "WHERE id = #{id} AND status = '1' AND del_flag = 0")
    int acceptRepair(@Param("id") String id, @Param("operator") String operator);

    /**
     * 派单：只给待维修(0)的单写维修人，避免与完工并发时把已完工单回写回待维修
     */
    @Update("UPDATE eq_repair SET handler = #{handler}, update_by = #{operator}, update_time = NOW() " +
            "WHERE id = #{id} AND status = '0' AND del_flag = 0")
    int assignHandler(@Param("id") String id,
                      @Param("handler") String handler,
                      @Param("operator") String operator);

    /**
     * 登记完工：只有待维修(0)的单可以推进到已完工待验收(1)，返回 0 表示状态已被其他请求改变。
     * 费用/维修人为空时沿用库内值（派单时可能已填维修人）。
     */
    @Update("UPDATE eq_repair SET status = '1', finish_time = #{finishTime}, " +
            "cost = IFNULL(#{cost,jdbcType=DECIMAL}, cost), " +
            "handler = IFNULL(#{handler,jdbcType=VARCHAR}, handler), " +
            "update_by = #{operator}, update_time = #{finishTime} " +
            "WHERE id = #{id} AND status = '0' AND del_flag = 0")
    int finishRepair(@Param("id") String id,
                     @Param("finishTime") Date finishTime,
                     @Param("cost") BigDecimal cost,
                     @Param("handler") String handler,
                     @Param("operator") String operator);

}
