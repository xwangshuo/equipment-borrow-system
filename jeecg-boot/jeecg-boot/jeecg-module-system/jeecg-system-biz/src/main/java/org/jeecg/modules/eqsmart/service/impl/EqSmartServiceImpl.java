package org.jeecg.modules.eqsmart.service.impl;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.jeecg.modules.eqsmart.domain.SceneItem;
import org.jeecg.modules.eqsmart.domain.SceneTemplate;
import org.jeecg.modules.eqsmart.mapper.EqSmartMapper;
import org.jeecg.modules.eqsmart.rule.EqSmartRules;
import org.jeecg.modules.eqsmart.service.IEqSmartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 智配方案业务实现。计算口径严格按蓝图 2.2：
 * 设备状态 ok/short/empty/maintenance 与覆盖率；同 category_id 替代取 available 降序前 3；
 * 场地筛选 status='1'、capacity>=people、开放时段覆盖；booking 冲突(0,1,3) + eq_reservation 兜底(ROOM/HELD/CONFIRMED/ACTIVE)；
 * 场地得分 60 起加分；总分 = round(设备平均覆盖 × 70 + (有场地 ? 30 : 0))；verdict 三档。
 */
@Service
public class EqSmartServiceImpl implements IEqSmartService {

    /** 场地冲突状态：0 待审核、1 已通过、3 使用中 */
    private static final Set<String> CONFLICT_BOOKING_STATUS = Set.of("0", "1", "3");
    /** 场地利用率参与状态：1,3,4 */
    private static final Set<String> UTIL_STATUS = Set.of("1", "3", "4");
    /** 场地推荐最多返回数量 */
    private static final int MAX_ROOMS = 4;

    /** 蓝图 2.1 固定 6 个场景 */
    private static final List<SceneTemplate> SCENES = List.of(
            new SceneTemplate("embedded", "嵌入式开发", "chip", "树莓派 + 示波器 + 万用表，覆盖嵌入式实验全流程",
                    List.of(new SceneItem("树莓派实验套件", 2), new SceneItem("数字示波器", 1),
                            new SceneItem("数字万用表", 2), new SceneItem("无线 AP", 1)),
                    List.of("嵌入式", "电子", "实验室"),
                    List.of("高价值设备建议提前 1 天提交申请")),
            new SceneTemplate("network", "网络工程", "share", "组网实验与机房运维的标准设备组合",
                    List.of(new SceneItem("华为交换机", 2), new SceneItem("无线 AP", 2),
                            new SceneItem("戴尔服务器", 1), new SceneItem("联想台式机", 2)),
                    List.of("网络", "机房"),
                    List.of("组网实验建议提前确认机房开放时段")),
            new SceneTemplate("electronics", "电子测量与调试", "experiment", "信号测量与电路调试配套设备",
                    List.of(new SceneItem("数字示波器", 2), new SceneItem("数字万用表", 2), new SceneItem("联想台式机", 1)),
                    List.of("电子", "实验"),
                    List.of("测量仪器使用后请归还至原位")),
            new SceneTemplate("showcase", "汇报展示", "video", "答辩汇报与多媒体演示场地设备",
                    List.of(new SceneItem("爱普生投影仪", 1), new SceneItem("希沃电子白板", 1), new SceneItem("联想台式机", 1)),
                    List.of("会议", "多媒体", "研讨"),
                    List.of("汇报场地建议提前一天预约并试机")),
            new SceneTemplate("maker", "3D 智造", "printer", "创意制作与原型验证的智造组合",
                    List.of(new SceneItem("3D 打印机", 2), new SceneItem("树莓派实验套件", 2), new SceneItem("联想台式机", 1)),
                    List.of("创客", "人工智能", "实验室"),
                    List.of("3D 打印耗时长，请预留充足制作时间")),
            new SceneTemplate("media", "文档数字化", "file-text", "资料扫描、打印与归档配套",
                    List.of(new SceneItem("佳能扫描仪", 1), new SceneItem("惠普激光打印机", 2), new SceneItem("联想台式机", 2)),
                    List.of("办公", "机房", "实验室"),
                    List.of("大批量打印请提前确认耗材库存"))
    );

    @Autowired
    private EqSmartMapper smartMapper;

    @Override
    public Result<Map<String, Object>> scenes() {
        String defaultDate = LocalDate.now().plusDays(1).toString();
        List<Map<String, Object>> sceneList = new ArrayList<>();
        for (SceneTemplate scene : SCENES) {
            sceneList.add(sceneView(scene));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("defaultDate", defaultDate);
        data.put("scenes", sceneList);
        return Result.OK(data);
    }

    @Override
    public Result<Map<String, Object>> match(String sceneKey, String date, String start, String end, Integer people) {
        SceneTemplate scene = findScene(sceneKey);
        if (scene == null) {
            return Result.error("未知场景：" + sceneKey);
        }

        LocalDate reqDate;
        String dateText = blank(date);
        try {
            reqDate = dateText.isEmpty() ? LocalDate.now().plusDays(1)
                    : LocalDate.parse(dateText, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            return Result.error("日期格式应为 YYYY-MM-DD");
        }
        LocalTime st;
        LocalTime et;
        try {
            st = blank(start).isEmpty() ? LocalTime.of(9, 0) : LocalTime.parse(blank(start));
            et = blank(end).isEmpty() ? LocalTime.of(12, 0) : LocalTime.parse(blank(end));
        } catch (Exception e) {
            return Result.error("时间格式应为 HH:mm");
        }
        if (!et.isAfter(st)) {
            return Result.error("结束时间必须晚于开始时间");
        }
        int peopleCount = people == null ? 1 : people;
        if (peopleCount < 1) {
            return Result.error("使用人数必须不小于 1");
        }

        List<EqEquipment> equipments = smartMapper.listEquipment();
        List<EqRoom> rooms = smartMapper.listRooms();
        List<EqBooking> bookings = smartMapper.listBookings();
        Map<String, String> categoryNames = loadCategoryNames();
        List<Map<String, Object>> reservations = smartMapper.listRoomReservations();

        LocalDateTime startDt = LocalDateTime.of(reqDate, st);
        LocalDateTime endDt = LocalDateTime.of(reqDate, et);
        long durationMinutes = et.toSecondOfDay() - st.toSecondOfDay();
        double durationHours = Math.round(durationMinutes / 360.0) / 10.0;

        // 设备方案
        List<Map<String, Object>> equipmentPlan = new ArrayList<>();
        int enoughCount = 0;
        int coverageSum = 0;
        for (SceneItem item : scene.getItems()) {
            Map<String, Object> plan = buildEquipmentPlan(item, equipments, categoryNames);
            equipmentPlan.add(plan);
            if (Boolean.TRUE.equals(plan.get("enough"))) {
                enoughCount++;
            }
            coverageSum += (int) plan.get("coverage");
        }

        // 场地方案
        List<Map<String, Object>> roomPlan = buildRoomPlan(rooms, bookings, reservations,
                reqDate, st, et, startDt, endDt, peopleCount, scene);

        boolean hasRoom = !roomPlan.isEmpty();
        // 平均覆盖率归一到 0–1：总分 = round(平均覆盖 × 70 + (有场地 ? 30 : 0))
        double avgFactor = scene.getItems().isEmpty() ? 0 : coverageSum * 1.0 / scene.getItems().size() / 100.0;
        int score = (int) Math.round(avgFactor * 70 + (hasRoom ? 30 : 0));

        String verdict;
        String verdictTone;
        if (enoughCount == scene.getItems().size() && hasRoom) {
            verdict = "方案可行";
            verdictTone = "ok";
        } else if (score >= 50) {
            verdict = "有缺口 · 可调整";
            verdictTone = "warn";
        } else {
            verdict = "暂不可行 · 请调整";
            verdictTone = "bad";
        }

        String summary;
        if (hasRoom) {
            String top = String.valueOf(roomPlan.get(0).get("name"));
            summary = scene.getItems().size() + " 类设备中 " + enoughCount + " 类可满足；推荐 "
                    + roomPlan.size() + " 个可用场地，首选 " + top + "。";
        } else {
            summary = scene.getItems().size() + " 类设备中 " + enoughCount + " 类可满足；该时段暂无可用场地。";
        }

        List<String> tips = buildTips(equipmentPlan, hasRoom);

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("sceneKey", scene.getKey());
        request.put("sceneName", scene.getName());
        request.put("date", reqDate.toString());
        request.put("start", st.toString());
        request.put("end", et.toString());
        request.put("people", peopleCount);
        request.put("durationHours", durationHours);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("request", request);
        result.put("score", score);
        result.put("verdict", verdict);
        result.put("verdictTone", verdictTone);
        result.put("summary", summary);
        result.put("equipmentPlan", equipmentPlan);
        result.put("roomPlan", roomPlan);
        result.put("tips", tips);
        Map<String, String> actions = new LinkedHashMap<>();
        actions.put("hallPath", "/equipment-center/eqEquipmentHall");
        actions.put("bookingPath", "/equipment-center/eqRoomBooking");
        result.put("actions", actions);
        return Result.OK(result);
    }

    // ==================== 设备方案 ====================

    private Map<String, Object> buildEquipmentPlan(SceneItem item, List<EqEquipment> equipments,
                                                    Map<String, String> categoryNames) {
        List<EqEquipment> matched = equipments.stream()
                .filter(e -> e.getEquipmentName() != null
                        && e.getEquipmentName().toLowerCase().contains(item.getName().toLowerCase()))
                .collect(Collectors.toList());
        EqEquipment primary = matched.isEmpty() ? null : matched.get(0);
        int available = matched.stream().mapToInt(e -> nz(e.getAvailableNum())).sum();
        int total = matched.stream().mapToInt(e -> nz(e.getTotalNum())).sum();
        String categoryId = primary == null ? "" : blank(primary.getCategoryId());
        String categoryName = categoryNames.getOrDefault(categoryId, categoryId);
        String status = primary == null ? "" : blank(primary.getStatus());
        int need = item.getNeed();

        boolean enough = available >= need;
        String state;
        String reason;
        if (enough) {
            state = "ok";
            reason = "可满足，当前 " + available + " 台可借";
        } else if (available > 0) {
            state = "short";
            reason = "部分满足，" + available + " 台可借，缺 " + (need - available) + " 台";
        } else if ("2".equals(status)) {
            state = "maintenance";
            reason = "维修中，当前 0 台可借，缺 " + need + " 台";
        } else {
            state = "empty";
            reason = "暂无可用设备，缺 " + need + " 台";
        }
        int coverage = need <= 0 ? 0 : Math.min(100, (int) Math.round(available * 100.0 / need));

        // 替代推荐：同 category_id、available>0、status='1'，排除已匹配设备，按 available 降序前 3
        List<Map<String, Object>> alternatives = new ArrayList<>();
        if (!enough && primary != null) {
            Set<String> matchedIds = matched.stream().map(EqEquipment::getId).collect(Collectors.toSet());
            List<EqEquipment> candidates = equipments.stream()
                    .filter(e -> !matchedIds.contains(e.getId()))
                    .filter(e -> categoryId.equals(blank(e.getCategoryId())))
                    .filter(e -> nz(e.getAvailableNum()) > 0 && "1".equals(e.getStatus()))
                    .sorted(Comparator.comparingInt((EqEquipment e) -> nz(e.getAvailableNum())).reversed())
                    .limit(3)
                    .collect(Collectors.toList());
            for (EqEquipment alt : candidates) {
                String altCategoryName = categoryNames.getOrDefault(blank(alt.getCategoryId()), "同类");
                Map<String, Object> altMap = new LinkedHashMap<>();
                altMap.put("id", alt.getId());
                altMap.put("name", alt.getEquipmentName());
                altMap.put("available", nz(alt.getAvailableNum()));
                altMap.put("total", nz(alt.getTotalNum()));
                altMap.put("location", blank(alt.getLocation()));
                altMap.put("categoryName", altCategoryName);
                altMap.put("reason", "同属" + altCategoryName + "类，可借 " + nz(alt.getAvailableNum()) + " 台");
                alternatives.add(altMap);
            }
        }

        Map<String, Object> plan = new LinkedHashMap<>();
        plan.put("id", primary == null ? "" : primary.getId());
        plan.put("name", item.getName());
        plan.put("categoryId", categoryId);
        plan.put("categoryName", categoryName);
        plan.put("need", need);
        plan.put("available", available);
        plan.put("total", total);
        plan.put("location", primary == null ? "" : blank(primary.getLocation()));
        plan.put("status", status);
        plan.put("enough", enough);
        plan.put("state", state);
        plan.put("coverage", coverage);
        plan.put("reason", reason);
        plan.put("alternatives", alternatives);
        return plan;
    }

    // ==================== 场地方案 ====================

    private List<Map<String, Object>> buildRoomPlan(List<EqRoom> rooms, List<EqBooking> bookings,
                                                     List<Map<String, Object>> reservations, LocalDate reqDate,
                                                     LocalTime st, LocalTime et, LocalDateTime startDt,
                                                     LocalDateTime endDt, int people, SceneTemplate scene) {
        List<Map<String, Object>> plan = new ArrayList<>();
        for (EqRoom room : rooms) {
            if (!"1".equals(room.getStatus())) {
                continue;
            }
            if (nz(room.getCapacity()) < people) {
                continue;
            }
            int openStart = EqSmartRules.toMinute(room.getOpenStart());
            int openEnd = EqSmartRules.toMinute(room.getOpenEnd());
            if (openStart < 0 || openEnd <= openStart) {
                continue;
            }
            // 开放时段覆盖请求时段
            if (st.toSecondOfDay() < openStart * 60 || et.toSecondOfDay() > openEnd * 60) {
                continue;
            }
            if (bookingConflict(bookings, room.getId(), reqDate, startDt, endDt)
                    || reservationConflict(reservations, room.getId(), startDt, endDt)) {
                continue;
            }
            plan.add(buildRoomView(room, bookings, reqDate, st, et, people, scene));
        }
        plan.sort(Comparator.comparingInt((Map<String, Object> m) -> (int) m.get("score")).reversed());
        return plan.size() > MAX_ROOMS ? new ArrayList<>(plan.subList(0, MAX_ROOMS)) : plan;
    }

    private Map<String, Object> buildRoomView(EqRoom room, List<EqBooking> bookings, LocalDate reqDate,
                                              LocalTime st, LocalTime et, int people, SceneTemplate scene) {
        List<EqBooking> dayBookings = bookings.stream()
                .filter(b -> room.getId().equals(b.getRoomId()))
                .filter(b -> b.getBookingDate() != null
                        && reqDate.toString().equals(new SimpleDateFormat("yyyy-MM-dd").format(b.getBookingDate())))
                .collect(Collectors.toList());

        int todayBookingCount = (int) dayBookings.stream()
                .filter(b -> CONFLICT_BOOKING_STATUS.contains(b.getStatus())).count();

        int openStart = EqSmartRules.toMinute(room.getOpenStart());
        int openEnd = EqSmartRules.toMinute(room.getOpenEnd());
        long overlap = 0;
        for (EqBooking b : dayBookings) {
            if (UTIL_STATUS.contains(b.getStatus())) {
                overlap += EqSmartRules.overlapMinutes(b.getStartTime(), b.getEndTime(), openStart, openEnd);
            }
        }
        int utilization = EqSmartRules.utilization(overlap, openEnd - openStart);

        int capacity = nz(room.getCapacity());
        int score = 60;
        String capacityReason;
        if (capacity >= people && capacity <= people * 2) {
            score += 25;
            capacityReason = "容量 " + capacity + " 人，刚好匹配";
        } else if (capacity <= people * 2.5) {
            score += 18;
            capacityReason = "容量 " + capacity + " 人，满足 " + people + " 人";
        } else {
            score += 8;
            capacityReason = "容量 " + capacity + " 人，宽松容纳 " + people + " 人";
        }

        String hitKeyword = null;
        String roomText = blank(room.getRoomName()) + " " + blank(room.getBuilding());
        for (String keyword : scene.getRoomKeywords()) {
            if (roomText.contains(keyword)) {
                hitKeyword = keyword;
                break;
            }
        }
        if (hitKeyword != null) {
            score += 10;
        }
        if (utilization < 30) {
            score += 5;
        }
        score = Math.min(100, score);

        String fit = score >= 90 ? "perfect" : score >= 75 ? "good" : "tight";

        List<String> reasons = new ArrayList<>();
        reasons.add(capacityReason);
        reasons.add(st + "-" + et + " 在开放时段 " + room.getOpenStart() + "-" + room.getOpenEnd() + " 内");
        reasons.add("与现有预约无冲突");
        if (hitKeyword != null) {
            reasons.add("场地名称含关键词「" + hitKeyword + "」");
        }

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", room.getId());
        view.put("name", room.getRoomName());
        view.put("building", room.getBuilding());
        view.put("floorNo", room.getFloorNo());
        view.put("capacity", capacity);
        view.put("openStart", room.getOpenStart());
        view.put("openEnd", room.getOpenEnd());
        view.put("score", score);
        view.put("fit", fit);
        view.put("available", true);
        view.put("conflict", false);
        view.put("reasons", reasons);
        view.put("todayBookings", todayBookingCount);
        view.put("utilization", utilization);
        return view;
    }

    /** booking 冲突：同场地、状态 0/1/3、日期相同、时间区间相交。 */
    private boolean bookingConflict(List<EqBooking> bookings, String roomId, LocalDate reqDate,
                                    LocalDateTime startDt, LocalDateTime endDt) {
        String dateStr = reqDate.toString();
        for (EqBooking b : bookings) {
            if (!roomId.equals(b.getRoomId())) {
                continue;
            }
            if (!CONFLICT_BOOKING_STATUS.contains(b.getStatus())) {
                continue;
            }
            if (b.getBookingDate() == null
                    || !dateStr.equals(new SimpleDateFormat("yyyy-MM-dd").format(b.getBookingDate()))) {
                continue;
            }
            LocalDateTime bs = toLocalDateTime(b.getStartTime());
            LocalDateTime be = toLocalDateTime(b.getEndTime());
            if (EqSmartRules.overlaps(bs, be, startDt, endDt)) {
                return true;
            }
        }
        return false;
    }

    /** eq_reservation 兜底冲突：ROOM 类型、占用态 HELD/CONFIRMED/ACTIVE、时间区间相交。 */
    private boolean reservationConflict(List<Map<String, Object>> reservations, String roomId,
                                        LocalDateTime startDt, LocalDateTime endDt) {
        for (Map<String, Object> r : reservations) {
            if (!roomId.equals(String.valueOf(r.get("resource_id")))) {
                continue;
            }
            LocalDateTime rs = toLocalDateTime(r.get("start_time"));
            LocalDateTime re = toLocalDateTime(r.get("end_time"));
            if (EqSmartRules.overlaps(rs, re, startDt, endDt)) {
                return true;
            }
        }
        return false;
    }

    // ==================== 提示与组装 ====================

    private List<String> buildTips(List<Map<String, Object>> equipmentPlan, boolean hasRoom) {
        List<String> tips = new ArrayList<>();
        for (Map<String, Object> plan : equipmentPlan) {
            String state = String.valueOf(plan.get("state"));
            if ("ok".equals(state)) {
                continue;
            }
            String name = String.valueOf(plan.get("name"));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> alternatives = (List<Map<String, Object>>) plan.get("alternatives");
            String altNames = alternatives.stream().map(a -> String.valueOf(a.get("name")))
                    .collect(Collectors.joining("、"));
            if ("maintenance".equals(state)) {
                tips.add(altNames.isEmpty() ? name + " 当前维修中，可关注归还动态"
                        : name + " 当前维修中，可改借同类的 " + altNames + " 或关注归还动态");
            } else {
                tips.add(altNames.isEmpty() ? name + " 暂无足够库存，可关注归还动态"
                        : name + " 库存不足，可改借同类的 " + altNames + " 或关注归还动态");
            }
        }
        tips.add("提交借用后需审批，建议至少提前 1 天");
        tips.add("场地预约通过后请按时签到，爽约将记入记录");
        if (!hasRoom) {
            tips.add("该时段无满足人数与开放时段的场地，可尝试缩短时长或改期");
        }
        return tips;
    }

    private Map<String, Object> sceneView(SceneTemplate scene) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (SceneItem item : scene.getItems()) {
            Map<String, Object> itemMap = new LinkedHashMap<>();
            itemMap.put("name", item.getName());
            itemMap.put("need", item.getNeed());
            items.add(itemMap);
        }
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("key", scene.getKey());
        view.put("name", scene.getName());
        view.put("icon", scene.getIcon());
        view.put("desc", scene.getDesc());
        view.put("items", items);
        view.put("roomKeywords", scene.getRoomKeywords());
        view.put("tips", scene.getTips());
        return view;
    }

    private SceneTemplate findScene(String sceneKey) {
        if (blank(sceneKey).isEmpty()) {
            return null;
        }
        for (SceneTemplate scene : SCENES) {
            if (scene.getKey().equals(sceneKey.trim())) {
                return scene;
            }
        }
        return null;
    }

    private Map<String, String> loadCategoryNames() {
        Map<String, String> map = new HashMap<>();
        for (Map<String, Object> row : smartMapper.listCategories()) {
            Object id = row.get("id");
            Object name = row.get("categoryName");
            if (id != null) {
                map.put(String.valueOf(id), name == null ? "" : String.valueOf(name));
            }
        }
        return map;
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.util.Date) {
            return LocalDateTime.ofInstant(((java.util.Date) value).toInstant(), ZoneId.systemDefault());
        }
        String text = String.valueOf(value);
        try {
            return LocalDateTime.parse(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int nz(Integer value) {
        return value == null ? 0 : value;
    }

    private static String blank(String value) {
        return value == null ? "" : value;
    }
}
