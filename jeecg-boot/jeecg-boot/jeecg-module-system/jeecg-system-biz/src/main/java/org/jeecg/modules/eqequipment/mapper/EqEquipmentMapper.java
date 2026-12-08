package org.jeecg.modules.eqequipment.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_equipment
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V2.0
 */
public interface EqEquipmentMapper extends BaseMapper<EqEquipment> {

    /**
     * 锁定设备行，串行化同一设备的审批/续借，避免并发超卖
     */
    @Select("SELECT id FROM eq_equipment WHERE id = #{id} AND del_flag = 0 FOR UPDATE")
    String lockById(@Param("id") String id);

    /**
     * 借出时扣减在库数量，库存不足则更新 0 行
     */
    @Update("UPDATE eq_equipment SET available_num = available_num - #{num}, update_time = NOW() " +
            "WHERE id = #{id} AND del_flag = 0 AND available_num >= #{num}")
    int deductStock(@Param("id") String id, @Param("num") Integer num);

    /**
     * 归还时回补在库数量：
     * 1. 只有正常（status=1）的设备回补，维修中/停用/报废保持 0，避免出现"维修中却显示可借"；
     * 2. LEAST 兜住历史脏数据，保证不突破 chk_eq_stock(available_num <= total_num)，
     *    否则约束异常会让整个归还事务回滚，用户还不了设备。
     */
    @Update("UPDATE eq_equipment SET available_num = CASE WHEN status = '1' " +
            "THEN LEAST(available_num + #{num}, total_num) ELSE 0 END, update_time = NOW() " +
            "WHERE id = #{id} AND del_flag = 0")
    int restoreStock(@Param("id") String id, @Param("num") Integer num);

    /**
     * 设备报修：把“正常”的设备置为“维修中”并清空可借量，维修期间不可再被借出。
     * 只更新 status='1' 的行，停用/报废等人工调整不会被覆盖。
     */
    @Update("UPDATE eq_equipment SET status = '2', available_num = 0, update_time = NOW() " +
            "WHERE id = #{id} AND del_flag = 0 AND status = '1'")
    int markUnderRepair(@Param("id") String id);

    /**
     * 维修验收通过后把设备恢复为正常，并按"总数 - 在借数"重算可借量。
     * 只更新仍处于维修中（status=2）的设备，避免覆盖并发的报废/停用人工调整。
     */
    @Update("UPDATE eq_equipment SET status = '1', available_num = GREATEST(total_num - #{onLoan}, 0), " +
            "update_time = NOW() WHERE id = #{id} AND del_flag = 0 AND status = '2'")
    int restoreNormalAfterRepair(@Param("id") String id, @Param("onLoan") Integer onLoan);

}
