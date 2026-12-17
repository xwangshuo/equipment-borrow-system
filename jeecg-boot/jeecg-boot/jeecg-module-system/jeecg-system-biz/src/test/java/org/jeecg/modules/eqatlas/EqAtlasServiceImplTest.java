package org.jeecg.modules.eqatlas;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import org.jeecg.modules.eqatlas.mapper.EqAtlasMapper;
import org.jeecg.modules.eqatlas.service.impl.EqAtlasServiceImpl;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 智图服务单测：Mock Mapper 喂入固定数据集，校验汇总口径、设备归属与房间视图字段。
 */
class EqAtlasServiceImplTest {

    private EqAtlasServiceImpl service;
    private EqAtlasMapper atlasMapper;

    @BeforeEach
    void setUp() {
        atlasMapper = mock(EqAtlasMapper.class);
        service = new EqAtlasServiceImpl();
        ReflectionTestUtils.setField(service, "atlasMapper", atlasMapper);
    }

    private static Date todayAt(int hour, int minute) {
        LocalDateTime ldt = LocalDate.now().atTime(hour, minute);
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

    private EqEquipment equipment(String id, String code, String name, String categoryId, String location,
                                  int total, int available, String status) {
        EqEquipment eq = new EqEquipment();
        eq.setId(id);
        eq.setEquipmentCode(code);
        eq.setEquipmentName(name);
        eq.setCategoryId(categoryId);
        eq.setLocation(location);
        eq.setTotalNum(total);
        eq.setAvailableNum(available);
        eq.setStatus(status);
        eq.setDelFlag(0);
        return eq;
    }

    private EqBooking booking(String id, String roomId, String applicant, String purpose,
                              Date start, Date end, int people, String status) {
        EqBooking booking = new EqBooking();
        booking.setId(id);
        booking.setRoomId(roomId);
        booking.setApplicantName(applicant);
        booking.setPurpose(purpose);
        booking.setBookingDate(start);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setNumPeople(people);
        booking.setStatus(status);
        booking.setDelFlag(0);
        return booking;
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("汇总指标、设备归属与未归属点位按蓝图口径返回")
    void overviewAssemblesSummaryAndAssignment() {
        List<EqRoom> rooms = List.of(
                room("room-001", "CD-A301", "计算机实验室 A301", "实验楼", "3", 40, "08:00", "22:00", "1"),
                room("room-007", "CD-B203", "嵌入式实验室 B203", "实验楼", "2", 20, "09:00", "21:00", "2"),
                room("room-006", "YT-305", "研讨室 305", "综合楼", "3", 12, "08:00", "22:00", "1"));
        List<EqEquipment> equipments = List.of(
                equipment("eq-001", "SB-0001", "联想台式机", "cate-001", "综合楼 305", 10, 8, "1"),
                equipment("eq-002", "SB-0002", "数字示波器", "cate-002", "实验楼 B202", 5, 4, "1"),
                equipment("eq-006", "SB-0006", "数字万用表", "cate-002", "实验楼 B203", 8, 0, "2"));
        List<EqBooking> bookings = List.of(
                booking("bk-1", "room-001", "王硕", "算法竞赛训练", todayAt(9, 0), todayAt(11, 0), 10, "1"),
                booking("bk-2", "room-001", "张晓", "课程设计", todayAt(14, 0), todayAt(16, 0), 8, "3"));

        when(atlasMapper.listRooms()).thenReturn(rooms);
        when(atlasMapper.listEquipment()).thenReturn(equipments);
        when(atlasMapper.listBookings()).thenReturn(bookings);
        when(atlasMapper.listCategories()).thenReturn(new ArrayList<>());

        Map<String, Object> result = service.overview();
        assertNotNull(result.get("generatedAt"));

        Map<String, Object> summary = (Map<String, Object>) result.get("summary");
        assertEquals(3, summary.get("roomsTotal"));
        assertEquals(2, summary.get("roomsOpen"));
        assertEquals(1, summary.get("roomsClosed"));
        assertEquals(3, summary.get("equipmentKinds"));
        assertEquals(23, summary.get("equipmentUnits"));
        assertEquals(12, summary.get("equipmentAvailable"));
        assertEquals(2, summary.get("todayBookings"));
        assertNotNull(summary.get("occupancyRate"));
        assertTrue(String.valueOf(summary.get("busiestRoom")).contains("A301"));

        List<Map<String, Object>> buildings = (List<Map<String, Object>>) result.get("buildings");
        assertEquals(2, buildings.size());

        // 综合楼 305 归属研讨室 305；B203 归属嵌入式实验室；B202 未归属
        Map<String, Object> room305 = findRoom(buildings, "room-006");
        assertEquals(1, ((List<?>) room305.get("equipment")).size());
        assertEquals(10, room305.get("equipmentTotal"));
        assertEquals(8, room305.get("equipmentAvailable"));

        Map<String, Object> roomB203 = findRoom(buildings, "room-007");
        assertEquals(1, ((List<?>) roomB203.get("equipment")).size());
        assertEquals("closed", roomB203.get("liveState"));

        List<Map<String, Object>> unassigned = (List<Map<String, Object>>) result.get("unassignedEquipment");
        assertEquals(1, unassigned.size());
        assertEquals("数字示波器", unassigned.get(0).get("equipmentName"));

        // 房间今日排程按开始时间升序，字段齐全
        Map<String, Object> roomA301 = findRoom(buildings, "room-001");
        assertEquals(2, roomA301.get("todayBookingCount"));
        List<Map<String, Object>> todayBookings = (List<Map<String, Object>>) roomA301.get("todayBookings");
        assertTrue(String.valueOf(todayBookings.get(0).get("startTime")).endsWith("09:00:00"));
        assertTrue(String.valueOf(todayBookings.get(1).get("startTime")).endsWith("14:00:00"));
        // 两段预约共 240 分钟，开放 840 分钟，240/840 ≈ 29
        assertEquals(29, roomA301.get("utilization"));
        assertEquals(29, roomA301.get("heat"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> findRoom(List<Map<String, Object>> buildings, String roomId) {
        for (Map<String, Object> building : buildings) {
            for (Map<String, Object> room : (List<Map<String, Object>>) building.get("rooms")) {
                if (roomId.equals(room.get("id"))) {
                    return room;
                }
            }
        }
        throw new IllegalArgumentException("room not found: " + roomId);
    }
}
