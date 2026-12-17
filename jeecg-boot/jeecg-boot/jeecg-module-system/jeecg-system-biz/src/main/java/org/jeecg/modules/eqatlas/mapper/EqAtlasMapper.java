package org.jeecg.modules.eqatlas.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqroom.entity.EqRoom;

/**
 * 资源智图只读查询 Mapper。复用现有 eq_room / eq_equipment / eq_booking / eq_category 表结构，
 * 不改动既有包与表结构。
 */
@Mapper
public interface EqAtlasMapper {

    /** 全部未删除场地，按楼栋、楼层、编号排序 */
    @Select("SELECT * FROM eq_room WHERE del_flag = 0 ORDER BY building, floor_no, room_code")
    List<EqRoom> listRooms();

    /** 未删除且未报废设备（status <> '4'） */
    @Select("SELECT * FROM eq_equipment WHERE del_flag = 0 AND status <> '4'")
    List<EqEquipment> listEquipment();

    /** 全部未删除场地预约，口径在服务层按状态/日期过滤 */
    @Select("SELECT * FROM eq_booking WHERE del_flag = 0")
    List<EqBooking> listBookings();

    /** 设备分类 ID -> 分类名称（兜底取不到时用 ID 展示） */
    @Select("SELECT id, category_name AS categoryName FROM eq_category WHERE del_flag = 0")
    List<Map<String, Object>> listCategories();
}
