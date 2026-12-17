package org.jeecg.modules.eqboard.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * @Description: 运营看板统计查询
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Mapper
public interface EqBoardMapper {

    /** 核心指标 */
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM eq_equipment WHERE del_flag = 0 AND status <> '4') AS equipmentCount, " +
            "(SELECT COALESCE(SUM(total_num),0) FROM eq_equipment WHERE del_flag = 0 AND status <> '4') AS equipmentTotal, " +
            "(SELECT COALESCE(SUM(available_num),0) FROM eq_equipment WHERE del_flag = 0 AND status <> '4') AS equipmentAvailable, " +
            "(SELECT COUNT(*) FROM eq_room WHERE del_flag = 0 AND status = '1') AS roomCount, " +
            "(SELECT COUNT(*) FROM eq_consumable WHERE del_flag = 0 AND status = '1') AS consumableCount, " +
            "(SELECT COUNT(*) FROM eq_consumable WHERE del_flag = 0 AND status = '1' AND available_num <= warn_threshold) AS lowStockCount, " +
            "(SELECT COUNT(*) FROM eq_apply WHERE del_flag = 0) AS applyCount, " +
            "(SELECT COUNT(*) FROM eq_apply WHERE del_flag = 0 AND status IN ('3','5')) AS onLoanCount, " +
            "(SELECT COALESCE(SUM(num),0) FROM eq_apply WHERE del_flag = 0 AND status IN ('3','5')) AS onLoanNum, " +
            "(SELECT COUNT(*) FROM eq_booking WHERE del_flag = 0 AND booking_date = CURDATE()) AS todayBookingCount, " +
            "(SELECT COUNT(*) FROM eq_booking WHERE del_flag = 0 AND status = '0') AS pendingBookingCount, " +
            "(SELECT COUNT(*) FROM eq_transfer WHERE del_flag = 0 AND status = '0') AS pendingTransferCount, " +
            "(SELECT COUNT(*) FROM eq_disposal WHERE del_flag = 0 AND status = '0') AS pendingDisposalCount, " +
            "(SELECT COALESCE(SUM(cost),0) FROM eq_repair WHERE del_flag = 0 AND repair_date >= DATE_FORMAT(CURDATE(),'%Y-%m-01')) AS monthRepairCost")
    Map<String, Object> summary();

    /** 设备状态分布 */
    @Select("SELECT status, COUNT(*) AS cnt, COALESCE(SUM(total_num),0) AS total FROM eq_equipment " +
            "WHERE del_flag = 0 GROUP BY status ORDER BY status")
    List<Map<String, Object>> equipmentStatus();

    /** 近 14 天借用申请趋势 */
    @Select("SELECT DATE_FORMAT(create_time,'%m-%d') AS day, COUNT(*) AS cnt FROM eq_apply " +
            "WHERE del_flag = 0 AND create_time >= DATE_SUB(CURDATE(), INTERVAL 13 DAY) " +
            "GROUP BY DATE_FORMAT(create_time,'%m-%d') ORDER BY day")
    List<Map<String, Object>> applyTrend();

    /** 场地预约热度 TOP5 */
    @Select("SELECT room_name AS name, COUNT(*) AS cnt FROM eq_booking " +
            "WHERE del_flag = 0 AND status IN ('1','3','4') GROUP BY room_name ORDER BY cnt DESC LIMIT 5")
    List<Map<String, Object>> roomTop();

    /** 近 6 个月维修成本 */
    @Select("SELECT DATE_FORMAT(repair_date,'%Y-%m') AS month, COALESCE(SUM(cost),0) AS cost FROM eq_repair " +
            "WHERE del_flag = 0 AND repair_date >= DATE_SUB(CURDATE(), INTERVAL 5 MONTH) " +
            "GROUP BY DATE_FORMAT(repair_date,'%Y-%m') ORDER BY month")
    List<Map<String, Object>> repairCost();

    /** 耗材领用 TOP5 */
    @Select("SELECT consumable_name AS name, COALESCE(SUM(num),0) AS total FROM eq_consume_record " +
            "WHERE del_flag = 0 AND status = '1' GROUP BY consumable_name ORDER BY total DESC LIMIT 5")
    List<Map<String, Object>> consumableTop();

    /** 借用申请状态分布 */
    @Select("SELECT status, COUNT(*) AS cnt FROM eq_apply WHERE del_flag = 0 GROUP BY status")
    List<Map<String, Object>> applyStatus();

    /** 场地预约状态分布 */
    @Select("SELECT status, COUNT(*) AS cnt FROM eq_booking WHERE del_flag = 0 GROUP BY status")
    List<Map<String, Object>> bookingStatus();

    /** 各院系资产分布（按所属部门） */
    @Select("SELECT COALESCE(NULLIF(sys_org_code,''),'未分配') AS dept, COALESCE(SUM(total_num),0) AS total " +
            "FROM eq_equipment WHERE del_flag = 0 AND status <> '4' GROUP BY sys_org_code ORDER BY total DESC LIMIT 6")
    List<Map<String, Object>> deptDistribution();

    // ==================== 统计报表（设计 2.1 统计报表员：利用率 / 借用 TOP10 / 维修费用） ====================

    /** 报表核心指标 */
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM eq_equipment WHERE del_flag = 0 AND status <> '4') AS equipmentCount, " +
            "(SELECT COALESCE(SUM(total_num),0) FROM eq_equipment WHERE del_flag = 0 AND status <> '4') AS equipmentTotal, " +
            "(SELECT COUNT(*) FROM eq_apply WHERE del_flag = 0 AND YEAR(create_time) = YEAR(CURDATE())) AS yearApplyCount, " +
            "(SELECT COUNT(*) FROM eq_apply WHERE del_flag = 0 AND status IN ('3','5')) AS onLoanCount, " +
            "(SELECT COUNT(*) FROM eq_apply WHERE del_flag = 0 AND status = '5') AS overdueCount, " +
            "(SELECT COUNT(*) FROM eq_booking WHERE del_flag = 0 AND status = '6') AS noShowCount, " +
            "(SELECT COUNT(*) FROM eq_booking WHERE del_flag = 0 AND status = '1') AS bookingApprovedCount, " +
            "(SELECT COALESCE(SUM(cost),0) FROM eq_repair WHERE del_flag = 0 AND YEAR(repair_date) = YEAR(CURDATE())) AS yearRepairCost")
    Map<String, Object> reportSummary();

    /** 设备利用率 TOP20：已借出/已归还/已超期的数量合计 ÷ 设备总量 */
    @Select("SELECT e.equipment_code AS code, e.equipment_name AS name, e.total_num AS totalNum, " +
            "COALESCE(SUM(CASE WHEN a.status IN ('2','3','5') THEN a.num ELSE 0 END),0) AS borrowNum, " +
            "ROUND(COALESCE(SUM(CASE WHEN a.status IN ('2','3','5') THEN a.num ELSE 0 END),0) * 100 / GREATEST(e.total_num,1),1) AS rate " +
            "FROM eq_equipment e LEFT JOIN eq_apply a ON a.equipment_id = e.id AND a.del_flag = 0 " +
            "WHERE e.del_flag = 0 AND e.status <> '4' " +
            "GROUP BY e.id, e.equipment_code, e.equipment_name, e.total_num " +
            "ORDER BY rate DESC, borrowNum DESC LIMIT 20")
    List<Map<String, Object>> utilization();

    /** 设备借用 TOP10（按申请单数） */
    @Select("SELECT equipment_name AS name, COUNT(*) AS cnt, COALESCE(SUM(num),0) AS totalNum " +
            "FROM eq_apply WHERE del_flag = 0 AND status IN ('2','3','4','5') " +
            "GROUP BY equipment_name ORDER BY cnt DESC, totalNum DESC LIMIT 10")
    List<Map<String, Object>> borrowTop10();

    /** 近 12 个月维修费用 */
    @Select("SELECT DATE_FORMAT(repair_date,'%Y-%m') AS month, COUNT(*) AS cnt, COALESCE(SUM(cost),0) AS cost " +
            "FROM eq_repair WHERE del_flag = 0 " +
            "AND repair_date >= DATE_SUB(DATE_FORMAT(CURDATE(),'%Y-%m-01'), INTERVAL 11 MONTH) " +
            "GROUP BY DATE_FORMAT(repair_date,'%Y-%m') ORDER BY month")
    List<Map<String, Object>> repairMonthly();
}
