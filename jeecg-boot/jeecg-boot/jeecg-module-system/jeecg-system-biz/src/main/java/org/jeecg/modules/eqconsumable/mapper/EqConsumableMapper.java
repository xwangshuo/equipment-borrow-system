package org.jeecg.modules.eqconsumable.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqconsumable.entity.EqConsumable;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_consumable
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqConsumableMapper extends BaseMapper<EqConsumable> {

    /** 锁定耗材行，串行化同一耗材的发放，避免并发超发 */
    @Select("SELECT id FROM eq_consumable WHERE id = #{id} AND del_flag = 0 FOR UPDATE")
    String lockById(@Param("id") String id);

    /** 发放时扣减可用数量，库存不足则更新 0 行 */
    @Update("UPDATE eq_consumable SET available_num = available_num - #{num}, update_time = NOW() " +
            "WHERE id = #{id} AND del_flag = 0 AND available_num >= #{num}")
    int deductStock(@Param("id") String id, @Param("num") Integer num);

    /** 退回时回补可用数量，用 LEAST 兜住历史脏数据 */
    @Update("UPDATE eq_consumable SET available_num = LEAST(available_num + #{num}, total_num), update_time = NOW() " +
            "WHERE id = #{id} AND del_flag = 0")
    int restoreStock(@Param("id") String id, @Param("num") Integer num);

    /** 某耗材已发放数量 */
    @Select("SELECT COALESCE(SUM(num), 0) FROM eq_consume_record WHERE del_flag = 0 " +
            "AND consumable_id = #{id} AND status = '1'")
    int sumIssued(@Param("id") String id);

    /** 低库存耗材（可用数量低于预警阈值且状态正常） */
    @Select("SELECT * FROM eq_consumable WHERE del_flag = 0 AND status = '1' " +
            "AND available_num <= warn_threshold ORDER BY available_num ASC LIMIT 10")
    List<EqConsumable> listLowStock();
}
