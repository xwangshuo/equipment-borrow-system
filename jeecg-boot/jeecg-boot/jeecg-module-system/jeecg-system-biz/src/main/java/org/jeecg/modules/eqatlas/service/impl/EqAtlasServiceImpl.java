package org.jeecg.modules.eqatlas.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jeecg.modules.eqatlas.mapper.EqAtlasMapper;
import org.jeecg.modules.eqatlas.rule.EqAtlasRules;
import org.jeecg.modules.eqatlas.service.IEqAtlasService;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 资源智图业务实现。计算口径严格按蓝图 1.2：
 * 数据源 eq_room / eq_equipment（排除 status='4'）/ eq_booking（del_flag=0）；
 * 当前占用状态 1,3；今日排程 0,1,3,4；liveState 判定顺序 closed → busy → soon(60 分钟内) → free。
 */
@Service
public class EqAtlasServiceImpl implements IEqAtlasService {

    /** 占用/统计有效状态：1 已通过、3 使用中 */
    private static final Set<String> OCCUPY_STATUS = new LinkedHashSet<>(List.of("1", "3"));
    /** 今日排程包含状态：0 待审核、1 已通过、3 使用中、4 已完成 */
    private static final Set<String> TODAY_STATUS = new LinkedHashSet<>(List.of("0", "1", "3", "4"));
    /** 利用率参与计算状态：1,3,4 */
    private static final Set<String> UTIL_STATUS = new LinkedHashSet<>(List.of("1", "3", "4"));
    /** soon 判定窗口（分钟） */
    private static final long SOON_WINDOW_MINUTES = 60L;

    @Autowired
    private EqAtlasMapper atlasMapper;

    @Override
    public Map<String, Object> overview() {
        List<EqRoom> rooms = atlasMapper.listRooms();
        List<EqEquipment> equipments = atlasMapper.listEquipment();
        List<EqBooking> bookings = atlasMapper.listBookings();
        Map<String, String> categoryNames = loadCategoryNames();

        Date now = new Date();
        String today = new SimpleDateFormat("yyyy-MM-dd").format(now);

        // 设备归属：房间编号与 location 不区分大小写匹配，匹配不上进未归属
        Map<String, List<EqEquipment>> roomEquip = new LinkedHashMap<>();
        List<EqEquipment> unassigned = new ArrayList<>();
        for (EqEquipment eq : equipments) {
            EqRoom owner = null;
            for (EqRoom room : rooms) {
                List<String> tokens = EqAtlasRules.roomTokens(room.getRoomName(), room.getRoomCode());
                if (EqAtlasRules.locationMatches(eq.getLocation(), tokens)) {
                    owner = room;
                    break;
                }
            }
            if (owner == null) {
                unassigned.add(eq);
            } else {
                roomEquip.computeIfAbsent(owner.getId(), k -> new ArrayList<>()).add(eq);
            }
        }

        // 按房间分组今日排程（0,1,3,4，booking_date=今天或 start_time 落在今天），按 start_time 升序
        Map<String, List<EqBooking>> todayByRoom = new HashMap<>();
        int todayBookingTotal = 0;
        for (EqBooking booking : bookings) {
            if (!isToday(booking, today)) {
                continue;
            }
            if (!TODAY_STATUS.contains(booking.getStatus())) {
                continue;
            }
            todayByRoom.computeIfAbsent(booking.getRoomId(), k -> new ArrayList<>()).add(booking);
            todayBookingTotal++;
        }
        for (List<EqBooking> list : todayByRoom.values()) {
            list.sort(Comparator.comparing(EqBooking::getStartTime,
                    Comparator.nullsLast(Comparator.naturalOrder())));
        }

        int roomsTotal = rooms.size();
        int roomsOpen = 0;
        int roomsBusy = 0;
        int roomsFree = 0;
        int roomsSoon = 0;
        int roomsClosed = 0;
        int equipmentKinds = equipments.size();
        int equipmentUnits = 0;
        int equipmentAvailable = 0;
        for (EqEquipment eq : equipments) {
            equipmentUnits += nz(eq.getTotalNum());
            equipmentAvailable += nz(eq.getAvailableNum());
        }

        Map<String, List<Map<String, Object>>> buildingMap = new LinkedHashMap<>();
        EqRoom busiest = null;
        int busiestUtil = 0;

        for (EqRoom room : rooms) {
            Map<String, Object> roomView = buildRoomView(room,
                    roomEquip.getOrDefault(room.getId(), Collections.emptyList()),
                    todayByRoom.getOrDefault(room.getId(), Collections.emptyList()),
                    now, categoryNames);
            String liveState = String.valueOf(roomView.get("liveState"));
            if ("1".equals(room.getStatus())) {
                roomsOpen++;
            } else {
                roomsClosed++;
            }
            if ("busy".equals(liveState)) {
                roomsBusy++;
            } else if ("soon".equals(liveState)) {
                roomsSoon++;
            } else if ("free".equals(liveState)) {
                roomsFree++;
            }

            int util = (int) roomView.get("utilization");
            if (util > busiestUtil) {
                busiestUtil = util;
                busiest = room;
            }

            String building = blank(room.getBuilding()).isEmpty() ? "未分配" : room.getBuilding();
            buildingMap.computeIfAbsent(building, k -> new ArrayList<>()).add(roomView);
        }

        int occupancyRate = roomsOpen > 0 ? (int) Math.round(roomsBusy * 100.0 / roomsOpen) : 0;
        String busiestRoom = busiest == null || busiestUtil == 0 ? "—" : busiest.getRoomName();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("roomsTotal", roomsTotal);
        summary.put("roomsOpen", roomsOpen);
        summary.put("roomsBusy", roomsBusy);
        summary.put("roomsFree", roomsFree);
        summary.put("roomsSoon", roomsSoon);
        summary.put("roomsClosed", roomsClosed);
        summary.put("equipmentKinds", equipmentKinds);
        summary.put("equipmentUnits", equipmentUnits);
        summary.put("equipmentAvailable", equipmentAvailable);
        summary.put("todayBookings", todayBookingTotal);
        summary.put("occupancyRate", occupancyRate);
        summary.put("busiestRoom", busiestRoom);

        List<Map<String, Object>> buildings = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : buildingMap.entrySet()) {
            Map<String, Object> building = new LinkedHashMap<>();
            building.put("name", entry.getKey());
            building.put("rooms", entry.getValue());
            buildings.add(building);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(now));
        result.put("summary", summary);
        result.put("buildings", buildings);
        result.put("unassignedEquipment", unassignedEquipmentView(unassigned));
        return result;
    }

    /** 组装单个房间的视图：实时状态、今日排程、室内设备、利用率/热度。 */
    private Map<String, Object> buildRoomView(EqRoom room, List<EqEquipment> equips,
                                              List<EqBooking> todayBookings, Date now,
                                              Map<String, String> categoryNames) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", room.getId());
        view.put("name", room.getRoomName());
        view.put("roomCode", room.getRoomCode());
        view.put("roomType", room.getRoomType());
        view.put("building", room.getBuilding());
        view.put("floorNo", room.getFloorNo());
        view.put("capacity", nz(room.getCapacity()));
        view.put("openStart", room.getOpenStart());
        view.put("openEnd", room.getOpenEnd());
        view.put("status", room.getStatus());

        List<Map<String, Object>> bookingViews = new ArrayList<>();
        EqBooking current = null;
        EqBooking next = null;
        for (EqBooking booking : todayBookings) {
            bookingViews.add(bookingView(booking));
            boolean inUse = OCCUPY_STATUS.contains(booking.getStatus());
            if (inUse && booking.getStartTime() != null && booking.getEndTime() != null
                    && !now.before(booking.getStartTime()) && now.before(booking.getEndTime())) {
                if (current == null) {
                    current = booking;
                }
            } else if (booking.getStartTime() != null && booking.getStartTime().after(now)) {
                if (next == null) {
                    next = booking;
                }
            }
        }

        String liveState;
        String liveLabel;
        String liveDetail;
        if (!"1".equals(room.getStatus())) {
            liveState = "closed";
            liveLabel = "2".equals(room.getStatus()) ? "停用" : "维护中";
            liveDetail = "";
        } else if (current != null) {
            liveState = "busy";
            liveLabel = "使用中";
            liveDetail = "至 " + EqAtlasRules.formatTime(current.getEndTime()) + " · " + blank(current.getPurpose());
        } else {
            EqBooking upcoming = null;
            for (EqBooking booking : todayBookings) {
                if (List.of("0", "1").contains(booking.getStatus())
                        && booking.getStartTime() != null && booking.getStartTime().after(now)) {
                    upcoming = booking;
                    break;
                }
            }
            long minutes = upcoming == null ? Long.MAX_VALUE
                    : (upcoming.getStartTime().getTime() - now.getTime()) / 60000L;
            if (upcoming != null && minutes <= SOON_WINDOW_MINUTES) {
                liveState = "soon";
                liveLabel = minutes + " 分钟后有预约";
                liveDetail = EqAtlasRules.formatTime(upcoming.getStartTime()) + " 开始 · " + blank(upcoming.getPurpose());
            } else {
                liveState = "free";
                liveLabel = "空闲";
                int openStartMin = EqAtlasRules.toMinute(room.getOpenStart());
                int nowMin = now.getHours() * 60 + now.getMinutes();
                liveDetail = openStartMin >= 0 && nowMin < openStartMin ? room.getOpenStart() + " 开放" : "暂无预约";
            }
        }

        view.put("liveState", liveState);
        view.put("liveLabel", liveLabel);
        view.put("liveDetail", liveDetail);
        view.put("currentBooking", current == null ? emptyBooking() : bookingView(current));
        view.put("nextBooking", next == null ? null : bookingView(next));
        view.put("todayBookingCount", todayBookings.size());
        view.put("todayBookings", bookingViews);

        List<Map<String, Object>> equipViews = new ArrayList<>();
        int equipmentTotal = 0;
        int equipmentAvailable = 0;
        for (EqEquipment eq : equips) {
            equipViews.add(equipView(eq));
            equipmentTotal += nz(eq.getTotalNum());
            equipmentAvailable += nz(eq.getAvailableNum());
        }
        view.put("equipment", equipViews);
        view.put("equipmentTotal", equipmentTotal);
        view.put("equipmentAvailable", equipmentAvailable);

        int openStartMin = EqAtlasRules.toMinute(room.getOpenStart());
        int openEndMin = EqAtlasRules.toMinute(room.getOpenEnd());
        long overlap = 0;
        for (EqBooking booking : todayBookings) {
            if (UTIL_STATUS.contains(booking.getStatus())) {
                overlap += EqAtlasRules.overlapMinutes(booking.getStartTime(), booking.getEndTime(), openStartMin, openEndMin);
            }
        }
        int utilization = EqAtlasRules.utilization(overlap, openEndMin - openStartMin);
        view.put("utilization", utilization);
        view.put("heat", utilization);
        return view;
    }

    private Map<String, Object> bookingView(EqBooking booking) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", booking.getId());
        map.put("applicantName", blank(booking.getApplicantName()));
        map.put("purpose", blank(booking.getPurpose()));
        map.put("startTime", EqAtlasRules.formatDateTime(booking.getStartTime()));
        map.put("endTime", EqAtlasRules.formatDateTime(booking.getEndTime()));
        map.put("numPeople", nz(booking.getNumPeople()));
        map.put("status", booking.getStatus());
        return map;
    }

    private Map<String, Object> emptyBooking() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", "");
        map.put("applicantName", "");
        map.put("purpose", "");
        map.put("startTime", "");
        map.put("endTime", "");
        map.put("numPeople", 0);
        map.put("status", "");
        return map;
    }

    private Map<String, Object> equipView(EqEquipment eq) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", eq.getId());
        map.put("equipmentName", eq.getEquipmentName());
        map.put("equipmentCode", eq.getEquipmentCode());
        map.put("location", blank(eq.getLocation()));
        map.put("totalNum", nz(eq.getTotalNum()));
        map.put("availableNum", nz(eq.getAvailableNum()));
        map.put("status", eq.getStatus());
        return map;
    }

    private List<Map<String, Object>> unassignedEquipmentView(List<EqEquipment> unassigned) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (EqEquipment eq : unassigned) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", eq.getId());
            map.put("equipmentName", eq.getEquipmentName());
            map.put("equipmentCode", eq.getEquipmentCode());
            map.put("categoryId", blank(eq.getCategoryId()));
            map.put("location", blank(eq.getLocation()));
            map.put("totalNum", nz(eq.getTotalNum()));
            map.put("availableNum", nz(eq.getAvailableNum()));
            map.put("status", eq.getStatus());
            list.add(map);
        }
        return list;
    }

    private Map<String, String> loadCategoryNames() {
        Map<String, String> map = new HashMap<>();
        for (Map<String, Object> row : atlasMapper.listCategories()) {
            Object id = row.get("id");
            Object name = row.get("categoryName");
            if (id != null) {
                map.put(String.valueOf(id), name == null ? "" : String.valueOf(name));
            }
        }
        return map;
    }

    /** 今日判定：booking_date = 今天，或 start_time 落在今天。 */
    private boolean isToday(EqBooking booking, String today) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        if (booking.getBookingDate() != null && today.equals(sdf.format(booking.getBookingDate()))) {
            return true;
        }
        return booking.getStartTime() != null && today.equals(sdf.format(booking.getStartTime()));
    }

    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }

    private static String blank(String value) {
        return value == null ? "" : value;
    }
}
