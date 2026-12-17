package org.jeecg.modules.eqsmart.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqroom.entity.EqRoom;

/**
 * 智配方案只读查询 Mapper。复用现有 eq_room / eq_equipment / eq_booking / eq_category / eq_reservation
 * 表结构，不改动既有包与表结构。
 */
@Mapper
public interface EqSmartMapper {

    /** 未删除且未报废设备（status <> '4'） */
    @Select("SELECT * FROM eq_equipment WHERE del_flag = 0 AND status <> '4'")
    List<EqEquipment> listEquipment();

    /** 全部未删除场地（服务层再按开放状态/容量/时段筛选） */
    @Select("SELECT * FROM eq_room WHERE del_flag = 0")
    List<EqRoom> listRooms();

    /** 全部未删除场地预约，冲突判断在服务层按状态/时间重叠完成 */
    @Select("SELECT * FROM eq_booking WHERE del_flag = 0")
    List<EqBooking> listBookings();

    /** 设备分类 ID -> 分类名称 */
    @Select("SELECT id, category_name AS categoryName FROM eq_category WHERE del_flag = 0")
    List<Map<String, Object>> listCategories();

    /** 场地时间账兜底：ROOM 类型且占用态 HELD/CONFIRMED/ACTIVE */
    @Select("SELECT * FROM eq_reservation WHERE resource_type = 'ROOM' AND state IN ('HELD','CONFIRMED','ACTIVE')")
    List<Map<String, Object>> listRoomReservations();
}
