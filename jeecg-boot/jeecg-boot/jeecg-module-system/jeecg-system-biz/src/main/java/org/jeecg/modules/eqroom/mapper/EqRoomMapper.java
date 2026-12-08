package org.jeecg.modules.eqroom.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.eqroom.entity.EqRoom;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_room
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqRoomMapper extends BaseMapper<EqRoom> {

    /** 开放中的场地，供预约下拉直接使用 */
    @Select("SELECT * FROM eq_room WHERE del_flag = 0 AND status = '1' ORDER BY room_type, room_code")
    List<EqRoom> listOpenRooms();

    /** 统计某场地在指定日期的有效预约数（待审核/已通过/使用中） */
    @Select("SELECT COUNT(*) FROM eq_booking WHERE del_flag = 0 AND room_id = #{roomId} " +
            "AND booking_date = #{bookingDate} AND status IN ('0','1','3')")
    int countBookingByDate(@Param("roomId") String roomId, @Param("bookingDate") String bookingDate);
}
