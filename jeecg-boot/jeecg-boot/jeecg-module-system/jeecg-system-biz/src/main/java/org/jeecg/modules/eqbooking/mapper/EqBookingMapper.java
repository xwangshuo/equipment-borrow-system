package org.jeecg.modules.eqbooking.mapper;

import java.util.Date;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqbooking.entity.EqBooking;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_booking
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqBookingMapper extends BaseMapper<EqBooking> {

    /** 锁定场地行，串行化同一场地的预约提交，避免并发下重复占位 */
    @Select("SELECT id FROM eq_room WHERE id = #{id} AND del_flag = 0 FOR UPDATE")
    String lockRoom(@Param("id") String id);

    /**
     * 时段冲突数：同一场地、时间区间相交、且处于占位状态（待审核/已通过/使用中）。
     * excludeId 用于编辑时排除自身。
     */
    @Select("<script>SELECT COUNT(*) FROM eq_booking WHERE del_flag = 0 AND room_id = #{roomId} " +
            "AND status IN ('0','1','3') " +
            "AND start_time &lt; #{endTime} AND end_time &gt; #{startTime} " +
            "<if test='excludeId != null'>AND id &lt;&gt; #{excludeId} </if>" +
            "</script>")
    int countConflict(@Param("roomId") String roomId,
                      @Param("startTime") Date startTime,
                      @Param("endTime") Date endTime,
                      @Param("excludeId") String excludeId);

    /** 把“已通过但未签到、且已过结束时间”的预约置为已爽约；返回影响行数 */
    @Update("UPDATE eq_booking SET status = '6', update_time = NOW() " +
            "WHERE del_flag = 0 AND status = '1' AND checkin_time IS NULL AND end_time < NOW()")
    int markNoShow();
}
