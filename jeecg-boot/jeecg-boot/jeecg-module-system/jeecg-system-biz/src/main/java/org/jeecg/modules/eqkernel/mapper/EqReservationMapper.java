package org.jeecg.modules.eqkernel.mapper;

import java.util.Collection;
import java.util.Date;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqkernel.entity.EqReservation;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface EqReservationMapper extends BaseMapper<EqReservation> {

    /**
     * 以 booking_id 为幂等键写入/更新占位。预约状态 CAS 已保证迁移合法，
     * 这里用 upsert 兼容历史单据补账与重复调用。
     */
    @Insert("INSERT INTO eq_reservation (id, resource_type, resource_id, booking_id, start_time, end_time, qty, state, create_time, update_time) "
            + "VALUES (#{id}, #{resourceType}, #{resourceId}, #{bookingId}, #{startTime}, #{endTime}, #{qty}, #{state}, NOW(3), NOW(3)) "
            + "ON DUPLICATE KEY UPDATE resource_type = VALUES(resource_type), resource_id = VALUES(resource_id), "
            + "start_time = VALUES(start_time), end_time = VALUES(end_time), qty = VALUES(qty), "
            + "state = VALUES(state), update_time = NOW(3)")
    int upsert(EqReservation reservation);

    /**
     * 只统计仍占位的状态；RELEASED 不参与冲突。
     */
    @Select("SELECT COUNT(*) FROM eq_reservation "
            + "WHERE resource_type = #{resourceType} AND resource_id = #{resourceId} "
            + "AND state IN ('HELD','CONFIRMED','ACTIVE') "
            + "AND start_time < #{end} AND end_time > #{start} "
            + "AND (#{excludeBookingId} IS NULL OR booking_id <> #{excludeBookingId})")
    int countConflicts(@Param("resourceType") String resourceType,
                       @Param("resourceId") String resourceId,
                       @Param("start") Date start,
                       @Param("end") Date end,
                       @Param("excludeBookingId") String excludeBookingId);

    @Select("SELECT IFNULL(SUM(qty), 0) FROM eq_reservation "
            + "WHERE resource_type = #{resourceType} AND resource_id = #{resourceId} "
            + "AND state IN ('HELD','CONFIRMED','ACTIVE') "
            + "AND start_time < #{end} AND end_time > #{start} "
            + "AND (#{excludeBookingId} IS NULL OR booking_id <> #{excludeBookingId})")
    int sumOccupied(@Param("resourceType") String resourceType,
                    @Param("resourceId") String resourceId,
                    @Param("start") Date start,
                    @Param("end") Date end,
                    @Param("excludeBookingId") String excludeBookingId);

    @Update("<script>UPDATE eq_reservation SET state = 'RELEASED', update_time = NOW(3) "
            + "WHERE state &lt;&gt; 'RELEASED' AND booking_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int releaseByBookingIds(@Param("ids") Collection<String> ids);
}
