package org.jeecg.modules.eqsmart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.jeecg.modules.eqsmart.mapper.EqSmartMapper;
import org.jeecg.modules.eqsmart.service.impl.EqSmartServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 智配方案服务单测：Mock Mapper 喂入固定数据集，校验场景模板、设备状态/替代、场地筛选/打分、
 * 总分口径、verdict 分档与 tips 条数。
 */
class EqSmartServiceImplTest {

    private EqSmartServiceImpl service;
    private EqSmartMapper smartMapper;

    @BeforeEach
    void setUp() {
        smartMapper = mock(EqSmartMapper.class);
        service = new EqSmartServiceImpl();
        ReflectionTestUtils.setField(service, "smartMapper", smartMapper);
        when(smartMapper.listCategories()).thenReturn(new ArrayList<>());
        when(smartMapper.listRoomReservations()).thenReturn(new ArrayList<>());
    }

    private static Date tomorrowAt(int hour, int minute) {
        LocalDateTime ldt = LocalDate.now().plusDays(1).atTime(hour, minute);
        return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
    }

    private EqRoom room(String id, String code, String name, String building, String floor,
                        int capacity, String openStart, String openEnd, String status) {
        EqRoom room = new EqRoom();
        room.setId(id);
        room.setRoomCode(code);
        room.setRoomName(name);
        room.setBuilding(building);
        room.setFloorNo(floor);
        room.setCapacity(capacity);
        room.setOpenStart(openStart);
        room.setOpenEnd(openEnd);
        room.setStatus(status);
        room.setDelFlag(0);
        return room;
    }

    private EqEquipment equipment(String id, String name, String categoryId, String location,
                                  int total, int available, String status) {
        EqEquipment eq = new EqEquipment();
        eq.setId(id);
        eq.setEquipmentCode("SB-" + id);
        eq.setEquipmentName(name);
        eq.setCategoryId(categoryId);
        eq.setLocation(location);
        eq.setTotalNum(total);
        eq.setAvailableNum(available);
        eq.setStatus(status);
        eq.setDelFlag(0);
        return eq;
    }

    private EqBooking booking(String id, String roomId, String status, Date start, Date end) {
        EqBooking booking = new EqBooking();
        booking.setId(id);
        booking.setRoomId(roomId);
        booking.setBookingDate(start);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setStatus(status);
        booking.setDelFlag(0);
        return booking;
    }

    private void stubBaseData() {
        when(smartMapper.listRooms()).thenReturn(List.of(
                room("room-001", "CD-A301", "计算机实验室 A301", "实验楼", "3", 40, "08:00", "22:00", "1"),
                room("room-007", "CD-B203", "嵌入式实验室 B203", "实验楼", "2", 20, "09:00", "21:00", "2"),
                room("room-004", "JF-101", "中心机房 101", "机房楼", "1", 20, "00:00", "23:59", "1"),
                room("room-005", "HY-201", "学术会议室 201", "综合楼", "2", 50, "08:00", "18:00", "1")));
        when(smartMapper.listEquipment()).thenReturn(List.of(
                equipment("eq-001", "联想台式机", "cate-001", "综合楼 305", 10, 8, "1"),
                equipment("eq-002", "数字示波器", "cate-002", "实验楼 B202", 5, 4, "1"),
                equipment("eq-006", "数字万用表", "cate-002", "实验楼 B203", 8, 0, "2"),
                equipment("eq-007", "树莓派实验套件", "cate-001", "创客实验室 A306", 12, 9, "1"),
                equipment("eq-003", "华为交换机", "cate-003", "网络机房 101", 3, 3, "1"),
                equipment("eq-008", "无线 AP", "cate-003", "实训楼走廊", 6, 6, "1"),
                equipment("eq-011", "戴尔服务器", "cate-003", "数据中心机房", 1, 1, "1")));
        // 机房 101 明日 09:00-11:00 已有通过预约，应被冲突排除
        when(smartMapper.listBookings()).thenReturn(List.of(
                booking("bk-1", "room-004", "1", tomorrowAt(9, 0), tomorrowAt(11, 0))));
    }

    @Test
    @DisplayName("scenes 返回固定 6 个场景，默认日期为明天")
    void scenesReturnsSixTemplates() {
        Result<Map<String, Object>> result = service.scenes();
        assertTrue(result.isSuccess());
        Map<String, Object> data = result.getResult();
        assertEquals(LocalDate.now().plusDays(1).toString(), data.get("defaultDate"));
        List<Map<String, Object>> scenes = (List<Map<String, Object>>) data.get("scenes");
        assertEquals(6, scenes.size());
        assertEquals("embedded", scenes.get(0).get("key"));
        List<Map<String, Object>> items = (List<Map<String, Object>>) scenes.get(0).get("items");
        assertEquals(4, items.size());
        assertEquals("树莓派实验套件", items.get(0).get("name"));
        assertEquals(2, items.get(0).get("need"));
    }

    @Test
    @DisplayName("非法参数返回 success=false 与中文提示")
    void matchRejectsInvalidParams() {
        stubBaseData();
        Result<Map<String, Object>> r1 = service.match("unknown-scene", null, null, null, null);
        assertFalse(r1.isSuccess());
        assertTrue(r1.getMessage().contains("未知场景"));

        Result<Map<String, Object>> r2 = service.match("embedded", "bad-date", null, null, null);
        assertFalse(r2.isSuccess());
        assertTrue(r2.getMessage().contains("日期"));

        Result<Map<String, Object>> r3 = service.match("embedded", null, "12:00", "09:00", null);
        assertFalse(r3.isSuccess());
        assertTrue(r3.getMessage().contains("结束时间"));

        Result<Map<String, Object>> r4 = service.match("embedded", null, null, null, 0);
        assertFalse(r4.isSuccess());
        assertTrue(r4.getMessage().contains("人数"));
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("嵌入式场景：设备状态/替代、场地筛选打分、总分与 verdict 口径正确")
    void matchEmbeddedHappyPath() {
        stubBaseData();
        Result<Map<String, Object>> result = service.match("embedded", null, "09:00", "12:00", 20);
        assertTrue(result.isSuccess());
        Map<String, Object> data = result.getResult();

        Map<String, Object> request = (Map<String, Object>) data.get("request");
        assertEquals("embedded", request.get("sceneKey"));
        assertEquals("09:00", request.get("start"));
        assertEquals("12:00", request.get("end"));
        assertEquals(20, request.get("people"));
        assertEquals(3.0, request.get("durationHours"));

        List<Map<String, Object>> equipmentPlan = (List<Map<String, Object>>) data.get("equipmentPlan");
        assertEquals(4, equipmentPlan.size());
        Map<String, Object> multimeter = equipmentPlan.stream()
                .filter(p -> "数字万用表".equals(p.get("name"))).findFirst().orElseThrow();
        assertEquals("maintenance", multimeter.get("state"));
        assertEquals(0, multimeter.get("coverage"));
        assertEquals(0, multimeter.get("available"));
        List<Map<String, Object>> alts = (List<Map<String, Object>>) multimeter.get("alternatives");
        assertEquals(1, alts.size());
        assertEquals("数字示波器", alts.get(0).get("name"));

        Map<String, Object> pi = equipmentPlan.stream()
                .filter(p -> "树莓派实验套件".equals(p.get("name"))).findFirst().orElseThrow();
        assertEquals("ok", pi.get("state"));
        assertEquals(100, pi.get("coverage"));

        List<Map<String, Object>> roomPlan = (List<Map<String, Object>>) data.get("roomPlan");
        // 机房 101 冲突排除、B203 停用排除；剩余 2 个可用场地
        assertEquals(2, roomPlan.size());
        Map<String, Object> first = roomPlan.get(0);
        assertTrue((Integer) first.get("score") >= 90);
        assertEquals("perfect", first.get("fit"));
        assertTrue((Boolean) first.get("available"));
        assertFalse((Boolean) first.get("conflict"));
        List<String> reasons = (List<String>) first.get("reasons");
        assertTrue(reasons.size() >= 3);
        assertTrue(reasons.stream().anyMatch(r -> r.contains("容量")));
        assertTrue(reasons.stream().anyMatch(r -> r.contains("开放时段")));
        assertTrue(reasons.stream().anyMatch(r -> r.contains("无冲突")));

        // 总分 = round(平均覆盖率归一 × 70 + 30)：平均覆盖 75% → round(0.75×70+30)=83；非全覆盖且 ≥50 → warn
        assertEquals(83, data.get("score"));
        assertEquals("有缺口 · 可调整", data.get("verdict"));
        assertEquals("warn", data.get("verdictTone"));
        String summary = String.valueOf(data.get("summary"));
        assertTrue(summary.contains("3 类可满足"));
        assertTrue(summary.contains("首选"));

        List<String> tips = (List<String>) data.get("tips");
        assertTrue(tips.size() >= 2);
        assertTrue(tips.stream().anyMatch(t -> t.contains("数字万用表") && t.contains("数字示波器")));
        assertTrue(tips.stream().anyMatch(t -> t.contains("提前 1 天")));

        Map<String, Object> actions = (Map<String, Object>) data.get("actions");
        assertEquals("/equipment-center/eqEquipmentHall", actions.get("hallPath"));
        assertEquals("/equipment-center/eqRoomBooking", actions.get("bookingPath"));
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("无可用场地时返回空场地方案并追加改期提示")
    void matchNoRoomAppendsTip() {
        stubBaseData();
        Result<Map<String, Object>> result = service.match("embedded", null, "09:00", "12:00", 100);
        assertTrue(result.isSuccess());
        Map<String, Object> data = result.getResult();
        List<Map<String, Object>> roomPlan = (List<Map<String, Object>>) data.get("roomPlan");
        assertTrue(roomPlan.isEmpty());
        List<String> tips = (List<String>) data.get("tips");
        assertTrue(tips.stream().anyMatch(t -> t.contains("无满足人数与开放时段的场地")));
        assertNotNull(data.get("verdict"));
    }
}
