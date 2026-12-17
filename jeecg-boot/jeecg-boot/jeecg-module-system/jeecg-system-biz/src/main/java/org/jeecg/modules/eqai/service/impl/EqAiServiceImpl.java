package org.jeecg.modules.eqai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqai.entity.EqAiFaq;
import org.jeecg.modules.eqai.mapper.EqAiFaqMapper;
import org.jeecg.modules.eqai.service.IEqAiService;
import org.jeecg.modules.eqai.tool.EqAiTool;
import org.jeecg.modules.eqai.tool.EqAiToolRegistry;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqbooking.service.IEqBookingService;
import org.jeecg.modules.eqconsumable.entity.EqConsumable;
import org.jeecg.modules.eqconsumable.service.IEqConsumableService;
import org.jeecg.modules.eqconsumerecord.entity.EqConsumeRecord;
import org.jeecg.modules.eqconsumerecord.service.IEqConsumeRecordService;
import org.jeecg.modules.eqdisposal.entity.EqDisposal;
import org.jeecg.modules.eqdisposal.service.IEqDisposalService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.equipment.entity.EqCategory;
import org.jeecg.modules.equipment.service.IEqCategoryService;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.jeecg.modules.eqroom.service.IEqRoomService;
import org.jeecg.modules.eqtransfer.entity.EqTransfer;
import org.jeecg.modules.eqtransfer.service.IEqTransferService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @Description: 实验室智能助手实现：先做意图识别，再按意图查实时数据或规则知识库，最后拼成自然语言回答；
 * v2.0 增加统一工具注册表、可解释调用轨迹（tool + elapsedMs）与同类替代推荐。
 */
@Service
public class EqAiServiceImpl implements IEqAiService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 内置评测集：问题 + 期望意图，覆盖 greeting/stats/todo/lowstock/room/consumable/recommend/equipment/alternative/faq×2/fallback 共 12 条 */
    private static final String[][] EVAL_CASES = {
            {"你好，你能做什么", "greeting"},
            {"平台整体资源概览一下", "stats"},
            {"当前待办有哪些", "todo"},
            {"哪些耗材低于预警线", "lowstock"},
            {"明天晚上 7 点有空的实验室", "room"},
            {"网线还剩多少", "consumable"},
            {"做嵌入式实验需要什么设备", "recommend"},
            {"数字示波器还有几台能借", "equipment"},
            {"台式机有没有平替设备", "alternative"},
            {"借用流程是什么", "faq"},
            {"设备坏了怎么报修", "faq"},
            {"今天天气怎么样", "fallback"},
    };

    /** 同类替代意图触发词 */
    private static final String[] ALT_TRIGGERS = {
            "替代", "平替", "换一个", "换成别的", "还有别的", "其他同类",
            "同类的还有", "借完了还能借", "同类替代", "替代品", "换别的", "同类还有"
    };

    /** 实验场景 -> 需要设备的名称片段，用来做“搭个 XX 实验要什么设备”的推荐 */
    private static final Map<String, String[]> SCENE = new LinkedHashMap<>();

    static {
        SCENE.put("嵌入式", new String[]{"树莓派", "示波器", "万用表", "焊台", "电源"});
        SCENE.put("单片机", new String[]{"树莓派", "示波器", "万用表", "焊台"});
        SCENE.put("物联网", new String[]{"树莓派", "无线", "服务器"});
        SCENE.put("网络", new String[]{"交换机", "无线", "服务器"});
        SCENE.put("组网", new String[]{"交换机", "无线", "服务器"});
        SCENE.put("电子", new String[]{"示波器", "万用表", "电源", "焊台"});
        SCENE.put("电路", new String[]{"示波器", "万用表", "电源"});
        SCENE.put("建模", new String[]{"3D", "打印"});
        SCENE.put("3d", new String[]{"3D", "打印"});
        SCENE.put("打印", new String[]{"3D", "打印"});
        SCENE.put("答辩", new String[]{"投影", "白板"});
        SCENE.put("汇报", new String[]{"投影", "白板"});
        SCENE.put("展示", new String[]{"投影", "白板"});
    }

    /** 口语 -> 台账设备名，命中后直接查库存 */
    private static final Map<String, String> EQUIP_ALIAS = new LinkedHashMap<>();

    static {
        EQUIP_ALIAS.put("台式机", "联想台式机");
        EQUIP_ALIAS.put("电脑", "联想台式机");
        EQUIP_ALIAS.put("示波器", "数字示波器");
        EQUIP_ALIAS.put("交换机", "华为交换机");
        EQUIP_ALIAS.put("投影", "爱普生投影仪");
        EQUIP_ALIAS.put("打印", "惠普激光打印机");
        EQUIP_ALIAS.put("万用表", "数字万用表");
        EQUIP_ALIAS.put("树莓派", "树莓派实验套件");
        EQUIP_ALIAS.put("无线", "无线 AP");
        EQUIP_ALIAS.put("3d打印", "3D 打印机");
        EQUIP_ALIAS.put("3d", "3D 打印机");
        EQUIP_ALIAS.put("扫描仪", "佳能扫描仪");
        EQUIP_ALIAS.put("服务器", "戴尔服务器");
        EQUIP_ALIAS.put("白板", "希沃电子白板");
    }

    @Autowired
    private IEqEquipmentService equipmentService;
    @Autowired
    private IEqRoomService roomService;
    @Autowired
    private IEqBookingService bookingService;
    @Autowired
    private IEqConsumableService consumableService;
    @Autowired
    private IEqConsumeRecordService consumeRecordService;
    @Autowired
    private IEqTransferService transferService;
    @Autowired
    private IEqDisposalService disposalService;
    @Autowired
    private EqAiFaqMapper faqMapper;
    @Autowired
    private IEqCategoryService categoryService;

    @Override
    public Map<String, Object> ask(String question, LoginUser user) {
        long t0 = System.currentTimeMillis();
        Map<String, Object> res = route(question, user);
        res.put("tool", toolBlock(res.get("intent"), t0));
        return res;
    }

    @Override
    public Map<String, Object> tools() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("total", EqAiToolRegistry.total());
        res.put("tools", EqAiToolRegistry.all());
        return res;
    }

    @Override
    public Map<String, Object> eval() {
        List<Map<String, Object>> cases = new ArrayList<>();
        int passed = 0;
        long totalMs = 0;
        for (String[] c : EVAL_CASES) {
            long t0 = System.currentTimeMillis();
            Map<String, Object> r = ask(c[0], null);
            long ms = System.currentTimeMillis() - t0;
            totalMs += ms;
            String actual = String.valueOf(r.get("intent"));
            boolean pass = c[1].equals(actual);
            if (pass) {
                passed++;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("question", c[0]);
            row.put("expectedIntent", c[1]);
            row.put("actualIntent", actual);
            row.put("pass", pass);
            row.put("ms", ms);
            cases.add(row);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("total", EVAL_CASES.length);
        res.put("passed", passed);
        res.put("accuracy", round2(passed * 100.0 / EVAL_CASES.length));
        res.put("avgMs", round1(totalMs / (double) EVAL_CASES.length));
        res.put("generatedAt", LocalDateTime.now().format(DT));
        res.put("cases", cases);
        return res;
    }

    // ---------------- 意图路由 ----------------

    private Map<String, Object> route(String question, LoginUser user) {
        String q = question == null ? "" : question.trim();
        Map<String, Object> res = new LinkedHashMap<>();
        if (q.isEmpty()) {
            res.put("intent", "empty");
            res.put("answer", "请直接问我：某设备还能不能借、某时段有没有空场地、耗材还剩多少，或者借用/报废规则。");
            res.put("items", Collections.emptyList());
            res.put("suggestions", defaultSuggestions());
            return res;
        }
        String lower = q.toLowerCase();

        if (isGreeting(lower)) {
            return build("greeting",
                    "我是 LabShare Platform 的智能助手，可以查设备可借数量、场地空闲时段、耗材余量，也能答借用、报废、盘点的规则。试试直接问“示波器还有几台能借”。",
                    Collections.emptyList(), defaultSuggestions());
        }
        if (containsAny(lower, "统计", "概览", "多少台", "总数", "运营", "整体", "汇总")) {
            return stats();
        }
        if (containsAny(lower, "待办", "待审批", "待审核", "积压", "待处理")) {
            return todo();
        }
        if (containsAny(lower, "低库存", "低于预警", "预警线", "库存不足", "该补货")) {
            return lowStock();
        }
        if (containsAny(lower, "场地", "实验室", "教室", "机房", "会议室", "有空", "空闲", "预约")) {
            if (containsAny(lower, "开放时间", "几点", "规则", "怎么预约", "冲突", "爽约", "提前多久")) {
                return faq(q);
            }
            return room(q, lower);
        }
        if (containsAny(lower, "耗材", "网线", "水晶头", "打印纸", "电池", "焊锡", "色带", "标签", "领用")) {
            if (containsAny(lower, "规则", "流程", "怎么", "如何", "归还", "要不要", "申请")) {
                return faq(q);
            }
            return consumable(lower);
        }
        if (containsAny(lower, "需要什么设备", "要哪些设备", "用什么设备", "推荐设备", "搭", "组建", "做什么实验", "清单")) {
            return recommend(q, lower);
        }
        // 同类替代：置于 equipment 泛化规则之前判断，避免“平替/替代”被库存关键词抢先
        if (containsAny(lower, ALT_TRIGGERS)) {
            Map<String, Object> alt = alternative(q, lower);
            if (alt != null) {
                return alt;
            }
            // 触发了替代意图但识别不出具体设备，回退规则知识库
            return faq(q);
        }
        if (containsAny(lower, "能借", "可借", "还有", "还剩", "剩余", "剩几", "几台", "库存", "库存量", "余量", "多少", "能不能借")) {
            return equipment(lower);
        }
        Map<String, Object> eq = equipment(lower);
        if (!"unknown".equals(eq.get("intent"))) {
            return eq;
        }
        return faq(q);
    }

    // ---------------- 设备库存 ----------------

    private Map<String, Object> equipment(String lower) {
        List<EqEquipment> all = equipmentService.list(new QueryWrapper<EqEquipment>()
                .eq("del_flag", 0).ne("status", "4"));
        // 完整设备名命中的优先级高于别名命中：问「3D 打印机」时不再把「惠普激光打印机」一并带出
        List<EqEquipment> directHits = new ArrayList<>();
        List<EqEquipment> aliasHits = new ArrayList<>();
        for (EqEquipment e : all) {
            String name = e.getEquipmentName() == null ? "" : e.getEquipmentName();
            String plain = name.replace(" ", "").toLowerCase();
            boolean hit = lower.replace(" ", "").contains(plain) || plain.contains(lower.replace(" ", ""));
            if (hit) {
                directHits.add(e);
                continue;
            }
            for (Map.Entry<String, String> en : EQUIP_ALIAS.entrySet()) {
                if (lower.contains(en.getKey()) && name.equals(en.getValue())) {
                    aliasHits.add(e);
                    break;
                }
            }
        }
        List<EqEquipment> hits = directHits.isEmpty() ? aliasHits : directHits;
        if (hits.isEmpty()) {
            return build("unknown", "", Collections.emptyList(), defaultSuggestions());
        }
        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (EqEquipment e : hits) {
            int total = e.getTotalNum() == null ? 0 : e.getTotalNum();
            int avail = e.getAvailableNum() == null ? 0 : e.getAvailableNum();
            String statusText = statusText(e.getStatus());
            sb.append(e.getEquipmentName()).append("：可借 ").append(avail).append(" 台 / 共 ")
                    .append(total).append(" 台，位置 ").append(nvl(e.getLocation()))
                    .append("，状态").append(statusText).append("。");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", e.getEquipmentName());
            item.put("desc", "可借 " + avail + " / 共 " + total + " 台 · " + nvl(e.getLocation()) + " · " + statusText);
            item.put("tag", avail > 0 ? "可借" : "暂不可借");
            item.put("tone", avail > 0 ? "ok" : "warn");
            items.add(item);
        }
        if (items.size() == 1) {
            sb.append("如果要借，去「资源中心 → 设备大厅」提交申请，审批通过后到保管员处领用。");
        }
        return build("equipment", sb.toString(), items, Arrays.asList(
                "借用流程是什么", "这个设备超期怎么算", "同类的还有哪些能借"));
    }

    // ---------------- 同类替代推荐（v2.0 新增） ----------------

    /**
     * 识别被指设备并推荐同分类下可借、状态正常的其他设备。
     *
     * @return 替代结果；识别不出设备时返回 null，由调用方回退 faq
     */
    private Map<String, Object> alternative(String raw, String lower) {
        List<EqEquipment> all = equipmentService.list(new QueryWrapper<EqEquipment>()
                .eq("del_flag", 0).ne("status", "4"));
        EqEquipment target = matchTarget(lower, all);
        if (target == null) {
            return null;
        }
        String catId = target.getCategoryId();
        String catName = categoryNames().getOrDefault(catId, nvl(catId));
        int avail = target.getAvailableNum() == null ? 0 : target.getAvailableNum();

        List<EqEquipment> others = new ArrayList<>();
        for (EqEquipment e : all) {
            if (e.getId() == null || e.getId().equals(target.getId())) {
                continue;
            }
            if (!Objects.equals(catId, e.getCategoryId())) {
                continue;
            }
            if (e.getAvailableNum() == null || e.getAvailableNum() <= 0) {
                continue;
            }
            if (!"1".equals(e.getStatus())) {
                continue;
            }
            others.add(e);
        }
        others.sort((a, b) -> Integer.compare(
                b.getAvailableNum() == null ? 0 : b.getAvailableNum(),
                a.getAvailableNum() == null ? 0 : a.getAvailableNum()));
        if (others.size() > 3) {
            others = new ArrayList<>(others.subList(0, 3));
        }

        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        sb.append(nvl(target.getEquipmentName())).append(" 当前可借 ").append(avail).append(" 台；");
        if (others.isEmpty()) {
            sb.append("同属").append(catName).append("暂无其他可借的同类设备。可以先去「资源中心 → 设备大厅」排队等待归还，或调整借用时间、更换实验场景方案。");
            return build("alternative", sb.toString(), Collections.emptyList(),
                    Arrays.asList("示波器还有几台能借", "做嵌入式实验需要什么设备", "借用流程是什么"));
        }
        sb.append("同属").append(catName).append("可替代设备：");
        for (EqEquipment e : others) {
            int a = e.getAvailableNum() == null ? 0 : e.getAvailableNum();
            int t = e.getTotalNum() == null ? 0 : e.getTotalNum();
            sb.append(e.getEquipmentName()).append("（可借 ").append(a).append(" 台 · ")
                    .append(nvl(e.getLocation())).append("）；");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", e.getEquipmentName());
            item.put("desc", "同类" + catName + " · 可借 " + a + " / 共 " + t + " 台 · " + nvl(e.getLocation()));
            item.put("tag", "可替代");
            item.put("tone", "ok");
            items.add(item);
        }
        sb.append("可去「资源中心 → 设备大厅」查看详情并提交借用申请。");
        return build("alternative", sb.toString(), items,
                Arrays.asList("这个设备超期怎么算", "做嵌入式实验需要什么设备", "借用流程是什么"));
    }

    /** 按别名 / 设备名在台账中匹配被指设备（有多个别名命中时取最长关键词，避免「3D打印机」被「打印」抢先命中） */
    private EqEquipment matchTarget(String lower, List<EqEquipment> all) {
        String plain = lower.replace(" ", "");
        Map.Entry<String, String> best = null;
        String bestKey = "";
        for (Map.Entry<String, String> en : EQUIP_ALIAS.entrySet()) {
            String key = en.getKey().replace(" ", "").toLowerCase();
            if (plain.contains(key) && key.length() > bestKey.length()) {
                best = en;
                bestKey = key;
            }
        }
        if (best != null) {
            for (EqEquipment e : all) {
                if (best.getValue().equals(nvl(e.getEquipmentName()))) {
                    return e;
                }
            }
        }
        for (EqEquipment e : all) {
            String p = nvl(e.getEquipmentName()).replace(" ", "").toLowerCase();
            if (!p.isEmpty() && plain.contains(p)) {
                return e;
            }
        }
        return null;
    }

    /** 类别 ID -> 类别名；类别服务不可用时返回空 Map，调用方用 categoryId 兜底 */
    private Map<String, String> categoryNames() {
        Map<String, String> map = new HashMap<>();
        if (categoryService == null) {
            return map;
        }
        try {
            List<EqCategory> list = categoryService.list();
            if (list != null) {
                for (EqCategory c : list) {
                    map.put(c.getId(), c.getCategoryName());
                }
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    // ---------------- 场地空闲 ----------------

    private Map<String, Object> room(String raw, String lower) {
        int people = 0;
        Matcher m = Pattern.compile("(\\d+)\\s*(人|位|个人)").matcher(raw);
        if (m.find()) {
            people = Integer.parseInt(m.group(1));
        }
        LocalDate day = LocalDate.now();
        if (raw.contains("后天")) {
            day = day.plusDays(2);
        } else if (raw.contains("明天")) {
            day = day.plusDays(1);
        }
        int hour = 19;
        Matcher hm = Pattern.compile("(\\d+)\\s*点").matcher(raw);
        if (hm.find()) {
            hour = Integer.parseInt(hm.group(1));
            if ((raw.contains("下午") || raw.contains("晚上")) && hour < 12) {
                hour += 12;
            }
        } else if (raw.contains("晚上")) {
            hour = 19;
        } else if (raw.contains("下午")) {
            hour = 14;
        } else if (raw.contains("上午")) {
            hour = 9;
        }
        if (hour < 0 || hour > 23) {
            hour = 19;
        }
        LocalDateTime start = LocalDateTime.of(day, LocalTime.of(hour, 0));
        LocalDateTime end = start.plusHours(2);
        String ss = start.format(DT);
        String es = end.format(DT);
        String timeText = start.format(DAY) + " " + String.format("%02d:00-%02d:00", hour, (hour + 2) % 24);

        List<EqRoom> rooms = roomService.list(new QueryWrapper<EqRoom>().eq("del_flag", 0).eq("status", "1"));
        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        int checked = 0;
        for (EqRoom r : rooms) {
            if (people > 0 && r.getCapacity() != null && r.getCapacity() < people) {
                continue;
            }
            String os = nvl(r.getOpenStart());
            String oe = nvl(r.getOpenEnd());
            String hhmm = String.format("%02d:00", hour);
            String endHm = String.format("%02d:00", (hour + 2) % 24);
            if (!os.isEmpty() && hhmm.compareTo(os) < 0) {
                continue;
            }
            if (!oe.isEmpty() && endHm.compareTo(oe) > 0) {
                continue;
            }
            checked++;
            long conflict = bookingService.count(new QueryWrapper<EqBooking>()
                    .eq("room_id", r.getId())
                    .in("status", "0", "1", "3")
                    .lt("start_time", es)
                    .gt("end_time", ss));
            if (conflict > 0) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", r.getRoomName());
            item.put("desc", nvl(r.getBuilding()) + nvl(r.getFloorNo()) + " · 容量 " + r.getCapacity()
                    + " 人 · 开放 " + os + "-" + oe);
            item.put("tag", "可预约");
            item.put("tone", "ok");
            items.add(item);
            if (items.size() >= 3) {
                break;
            }
        }
        if (items.isEmpty()) {
            return build("room",
                    "按 " + timeText + (people > 0 ? "、" + people + " 人" : "") + " 查了 " + rooms.size()
                            + " 个场地，暂无满足条件的空闲场地。可以换个时段，或到「场地预约」页看当天日程。",
                    Collections.emptyList(), Arrays.asList("明天上午 9 点有空的场地", "场地开放时间", "预约冲突怎么判"));
        }
        sb.append("按 ").append(timeText);
        if (people > 0) {
            sb.append("、").append(people).append(" 人");
        }
        sb.append(" 筛选，共 ").append(checked).append(" 个场地符合开放时段和容量，其中 ")
                .append(items.size()).append(" 个时段空闲：");
        for (Map<String, Object> it : items) {
            sb.append(it.get("title")).append("（").append(it.get("desc")).append("）；");
        }
        sb.append("可直接去「资源中心 → 场地预约」提交。");
        return build("room", sb.toString(), items, Arrays.asList("晚上 7 点呢", "这个场地开放到几点", "预约要提前多久"));
    }

    // ---------------- 耗材 ----------------

    private Map<String, Object> consumable(String lower) {
        List<EqConsumable> all = consumableService.list(new QueryWrapper<EqConsumable>().eq("del_flag", 0));
        List<EqConsumable> hits = new ArrayList<>();
        for (EqConsumable c : all) {
            String name = c.getConsumableName() == null ? "" : c.getConsumableName().replace(" ", "").toLowerCase();
            if (lower.replace(" ", "").contains(name) || name.contains(lower.replace(" ", ""))) {
                hits.add(c);
            } else if (lower.contains("网线") && name.contains("网线")) {
                hits.add(c);
            } else if (lower.contains("打印纸") && name.contains("打印纸")) {
                hits.add(c);
            }
        }
        if (hits.isEmpty()) {
            return consumableOverview();
        }
        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (EqConsumable c : hits) {
            int avail = c.getAvailableNum() == null ? 0 : c.getAvailableNum();
            int warn = c.getWarnThreshold() == null ? 0 : c.getWarnThreshold();
            boolean low = avail <= warn;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", c.getConsumableName());
            item.put("desc", "可用 " + avail + " " + nvl(c.getUnit()) + " / 共 " + c.getTotalNum()
                    + " · 预警线 " + warn + " · " + nvl(c.getLocation()));
            item.put("tag", low ? "低于预警" : "库存正常");
            item.put("tone", low ? "warn" : "ok");
            items.add(item);
            sb.append(c.getConsumableName()).append(" 可用 ").append(avail).append(" ").append(nvl(c.getUnit()))
                    .append("，预警线 ").append(warn).append(low ? "，已低于预警线，建议补货。" : "，库存充足。");
        }
        sb.append("耗材在「业务办理 → 耗材领用」提交，发放后扣库存，不需要归还。");
        return build("consumable", sb.toString(), items, Arrays.asList("耗材领用规则", "低库存有哪些", "耗材要归还吗"));
    }

    // ---------------- 场景推荐 ----------------

    private Map<String, Object> recommend(String raw, String lower) {
        List<EqEquipment> all = equipmentService.list(new QueryWrapper<EqEquipment>()
                .eq("del_flag", 0).ne("status", "4"));
        LinkedHashSet<String> names = new LinkedHashSet<>();
        LinkedHashSet<String> blockedNames = new LinkedHashSet<>();
        String sceneName = null;
        for (Map.Entry<String, String[]> en : SCENE.entrySet()) {
            if (lower.contains(en.getKey())) {
                if (sceneName == null) {
                    sceneName = en.getKey();
                }
                for (String frag : en.getValue()) {
                    for (EqEquipment e : all) {
                        String name = nvl(e.getEquipmentName());
                        if (!name.contains(frag)) {
                            continue;
                        }
                        int avail = e.getAvailableNum() == null ? 0 : e.getAvailableNum();
                        if (avail > 0) {
                            names.add(e.getId());
                        } else {
                            blockedNames.add(name);
                        }
                    }
                }
            }
        }
        if (names.isEmpty()) {
            return equipment(lower);
        }
        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder("按「").append(sceneName).append("」实验场景，当前可借的设备有：");
        int count = 0;
        int totalUnits = 0;
        for (EqEquipment e : all) {
            if (!names.contains(e.getId())) {
                continue;
            }
            int avail = e.getAvailableNum() == null ? 0 : e.getAvailableNum();
            totalUnits += avail;
            count++;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", e.getEquipmentName());
            item.put("desc", "可借 " + avail + " / 共 " + e.getTotalNum() + " 台 · " + nvl(e.getLocation()));
            item.put("tag", "可借");
            item.put("tone", "ok");
            items.add(item);
            sb.append(e.getEquipmentName()).append(" ").append(avail).append(" 台；");
        }
        sb.append("共 ").append(count).append(" 类 ").append(totalUnits)
                .append(" 台可用。都在「资源中心 → 设备大厅」，可一次提交多台借用申请，审批通过后统一领用。");
        if (!blockedNames.isEmpty()) {
            sb.append("注意：");
            for (String bn : blockedNames) {
                sb.append(bn).append("、");
            }
            sb.setLength(sb.length() - 1);
            sb.append(" 当前全部借出或在维修，暂不可借，建议先排队或改借同类。");
        }
        return build("recommend", sb.toString(), items, Arrays.asList(
                "嵌入式实验要什么设备", "网络实验要什么设备", "借用流程是什么", "这批设备借 7 天够吗"));
    }

    // ---------------- 耗材总览 / 低库存 ----------------

    private Map<String, Object> lowStock() {
        List<EqConsumable> low = consumableService.listLowStock();
        if (low.isEmpty()) {
            return build("lowstock", "当前没有低于预警线的耗材，全部品类库存都在安全区间。", Collections.emptyList(),
                    Arrays.asList("耗材还剩多少", "耗材领用规则", "耗材要归还吗"));
        }
        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder("当前有 ").append(low.size()).append(" 项低于预警线：");
        for (EqConsumable c : low) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", c.getConsumableName());
            item.put("desc", "可用 " + c.getAvailableNum() + " " + nvl(c.getUnit()) + " · 预警线 "
                    + c.getWarnThreshold() + " · " + nvl(c.getLocation()));
            item.put("tag", "需补货");
            item.put("tone", "warn");
            items.add(item);
            sb.append(c.getConsumableName()).append("（可用 ").append(c.getAvailableNum()).append("，预警线 ")
                    .append(c.getWarnThreshold()).append("）；");
        }
        sb.append("建议在「耗材台账」里做入库或直接联系供应商补货。");
        return build("lowstock", sb.toString(), items, Arrays.asList("网线还剩多少", "耗材领用规则", "怎么入库"));
    }

    private Map<String, Object> consumableOverview() {
        List<EqConsumable> all = consumableService.list(new QueryWrapper<EqConsumable>()
                .eq("del_flag", 0).orderByAsc("available_num"));
        List<Map<String, Object>> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder("台账共 ").append(all.size()).append(" 类耗材，按可用量从少到多：");
        int limit = Math.min(6, all.size());
        for (int i = 0; i < limit; i++) {
            EqConsumable c = all.get(i);
            boolean low = c.getAvailableNum() != null && c.getWarnThreshold() != null
                    && c.getAvailableNum() <= c.getWarnThreshold();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", c.getConsumableName());
            item.put("desc", "可用 " + c.getAvailableNum() + " " + nvl(c.getUnit()) + " / 共 " + c.getTotalNum()
                    + " · " + nvl(c.getLocation()));
            item.put("tag", low ? "低于预警" : "正常");
            item.put("tone", low ? "warn" : "ok");
            items.add(item);
            sb.append(c.getConsumableName()).append(" ").append(c.getAvailableNum()).append(" ").append(nvl(c.getUnit())).append("；");
        }
        return build("consumable", sb.toString(), items, Arrays.asList("低库存有哪些", "网线还剩多少", "耗材领用规则"));
    }

    // ---------------- 统计 / 待办 ----------------

    private Map<String, Object> stats() {
        List<EqEquipment> eqs = equipmentService.list(new QueryWrapper<EqEquipment>().eq("del_flag", 0));
        int types = eqs.size();
        int total = 0;
        int avail = 0;
        for (EqEquipment e : eqs) {
            total += e.getTotalNum() == null ? 0 : e.getTotalNum();
            avail += e.getAvailableNum() == null ? 0 : e.getAvailableNum();
        }
        long rooms = roomService.count(new QueryWrapper<EqRoom>().eq("del_flag", 0).eq("status", "1"));
        long consumables = consumableService.count(new QueryWrapper<EqConsumable>().eq("del_flag", 0));
        List<EqConsumable> low = consumableService.listLowStock();
        long pendingBooking = bookingService.count(new QueryWrapper<EqBooking>().eq("del_flag", 0).eq("status", "0"));

        List<Map<String, Object>> items = new ArrayList<>();
        items.add(kv("设备", types + " 类 / " + total + " 台", "可借 " + avail + " 台", "ok"));
        items.add(kv("场地", rooms + " 个开放", "含实验室、机房、会议室", "ok"));
        items.add(kv("耗材", consumables + " 类", "低于预警 " + low.size() + " 项", low.isEmpty() ? "ok" : "warn"));
        items.add(kv("待审核预约", pendingBooking + " 单", "可在运营看板查看趋势", pendingBooking > 0 ? "warn" : "ok"));

        String answer = "平台当前：设备 " + types + " 类共 " + total + " 台，可借 " + avail + " 台；开放场地 "
                + rooms + " 个；耗材 " + consumables + " 类，其中 " + low.size() + " 项低于预警线；待审核场地预约 "
                + pendingBooking + " 单。";
        if (!low.isEmpty()) {
            answer += "建议优先补货：" + low.get(0).getConsumableName() + "（可用 " + low.get(0).getAvailableNum() + "）。";
        }
        return build("stats", answer, items, Arrays.asList("低库存有哪些", "近 14 天借用趋势", "待审批有哪些"));
    }

    private Map<String, Object> todo() {
        long booking = bookingService.count(new QueryWrapper<EqBooking>().eq("del_flag", 0).eq("status", "0"));
        long consume = consumeRecordService.count(new QueryWrapper<EqConsumeRecord>().eq("del_flag", 0).eq("status", "0"));
        long transfer = transferService.count(new QueryWrapper<EqTransfer>().eq("del_flag", 0).eq("status", "0"));
        long disposal = disposalService.count(new QueryWrapper<EqDisposal>().eq("del_flag", 0).eq("status", "0"));
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(kv("场地预约待审核", booking + " 单", "资源中心 → 场地预约", booking > 0 ? "warn" : "ok"));
        items.add(kv("耗材领用待发放", consume + " 单", "业务办理 → 耗材领用", consume > 0 ? "warn" : "ok"));
        items.add(kv("资产调拨待审批", transfer + " 单", "资产运维 → 资产调拨", transfer > 0 ? "warn" : "ok"));
        items.add(kv("报废单待鉴定", disposal + " 单", "资产运维 → 资产报废", disposal > 0 ? "warn" : "ok"));
        String answer = "当前待办：" + booking + " 单场地预约待审核、" + consume + " 单耗材领用待发放、"
                + transfer + " 单调拨待审批、" + disposal + " 单报废待鉴定。";
        return build("todo", answer, items, Arrays.asList("怎么审核预约", "报废流程", "调拨怎么走"));
    }

    // ---------------- 规则知识库 ----------------

    private Map<String, Object> faq(String q) {
        List<EqAiFaq> list = faqMapper.selectList(new QueryWrapper<EqAiFaq>().eq("del_flag", 0));
        EqAiFaq best = null;
        int bestScore = 0;
        for (EqAiFaq f : list) {
            if (f.getKeywords() == null) {
                continue;
            }
            int score = 0;
            for (String kw : f.getKeywords().split(",")) {
                String k = kw.trim();
                if (!k.isEmpty() && q.contains(k)) {
                    // 关键词越长越具体，权重越高，避免“流程”这种泛词抢占
                    score += k.length();
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = f;
            }
        }
        if (best == null) {
            return build("fallback",
                    "这个问题我暂时没覆盖到。可以问我：某设备还能不能借、某时段有没有空场地、耗材还剩多少，或者借用/报废/盘点的流程。",
                    Collections.emptyList(), defaultSuggestions());
        }
        return build("faq", best.getAnswer(), Collections.emptyList(), related(best));
    }

    private List<String> related(EqAiFaq f) {
        if ("借用".equals(f.getCategory())) {
            return Arrays.asList("借用流程是什么", "超期怎么处理", "设备坏了怎么赔");
        }
        if ("场地".equals(f.getCategory())) {
            return Arrays.asList("场地开放时间", "预约冲突怎么判", "爽约会怎样");
        }
        if ("耗材".equals(f.getCategory())) {
            return Arrays.asList("耗材要归还吗", "低库存有哪些", "网线还剩多少");
        }
        if ("资产".equals(f.getCategory())) {
            return Arrays.asList("报废流程", "调拨怎么走", "盘点差异怎么处理");
        }
        return defaultSuggestions();
    }

    // ---------------- 工具方法 ----------------

    private Map<String, Object> build(String intent, String answer, List<Map<String, Object>> items, List<String> suggestions) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("intent", intent);
        res.put("answer", answer);
        res.put("items", items);
        res.put("suggestions", suggestions);
        return res;
    }

    /** 组装本次问答的工具调用轨迹：注册表信息 + 真实耗时 */
    private Map<String, Object> toolBlock(Object intentObj, long t0) {
        EqAiTool tool = EqAiToolRegistry.byIntent(String.valueOf(intentObj));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", tool.getName());
        m.put("label", tool.getLabel());
        m.put("description", tool.getDescription());
        m.put("readOnly", Boolean.TRUE);
        m.put("elapsedMs", Math.max(0, System.currentTimeMillis() - t0));
        return m;
    }

    private Map<String, Object> kv(String title, String value, String desc, String tone) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("desc", value + " · " + desc);
        m.put("tag", value);
        m.put("tone", tone);
        return m;
    }

    private boolean isGreeting(String q) {
        return q.equals("你好") || q.equals("hi") || q.equals("hello") || q.contains("在吗") || q.contains("你能做什么");
    }

    private boolean containsAny(String q, String... keys) {
        for (String k : keys) {
            if (q.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private String statusText(String status) {
        if ("1".equals(status)) {
            return "正常";
        }
        if ("2".equals(status)) {
            return "维修中";
        }
        if ("3".equals(status)) {
            return "停用";
        }
        if ("4".equals(status)) {
            return "报废";
        }
        return "未知";
    }

    private String nvl(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private List<String> defaultSuggestions() {
        return Arrays.asList("示波器还有几台能借", "明天晚上 7 点找 20 人的实验室", "耗材还剩多少", "借用流程是什么");
    }
}
