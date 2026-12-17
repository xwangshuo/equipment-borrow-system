package org.jeecg.modules.eqai.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能助手 2.0 统一工具注册表。
 * 清单与蓝图 3.1 严格一致，共 11 个只读工具；顺序即展示顺序。
 */
public final class EqAiToolRegistry {

    private static final List<EqAiTool> TOOLS = new ArrayList<>();

    /** 内部意图 -> 工具名，用于问答响应中回填 tool 轨迹 */
    private static final Map<String, String> INTENT_TO_NAME = new LinkedHashMap<>();

    static {
        register(new EqAiTool("assistant.greeting", "问候与能力介绍",
                "问候语应答，介绍助手可查询的设备、场地、耗材与规则能力范围。",
                "greeting", Arrays.asList("你好，你能做什么", "在吗，介绍一下你的功能")));
        register(new EqAiTool("platform.stats", "平台资源总览",
                "汇总设备、场地、耗材与待审核预约等平台整体资源概况。",
                "stats", Arrays.asList("平台整体资源概览", "设备场地耗材一共有多少")));
        register(new EqAiTool("todo.pending", "待办统计",
                "统计待审核预约、待发放领用、待审批调拨与待鉴定报废等待办事项。",
                "todo", Arrays.asList("当前有哪些待办", "待审批积压了多少")));
        register(new EqAiTool("stock.low", "低库存预警",
                "列出可用量低于预警线、需要补货的耗材品类。",
                "lowstock", Arrays.asList("哪些耗材低于预警线", "还有什么库存不足需要补货")));
        register(new EqAiTool("room.availability", "场地空闲查询",
                "按时段、人数筛选当前开放且无预约冲突的空闲场地。",
                "room", Arrays.asList("明天晚上 7 点有空的实验室", "20 人下午有空的会议室")));
        register(new EqAiTool("consumable.stock", "耗材库存查询",
                "查询指定耗材的可用量、预警线与存放位置。",
                "consumable", Arrays.asList("网线还剩多少", "打印纸库存还有多少")));
        register(new EqAiTool("scene.recommend", "实验场景设备推荐",
                "按实验场景（嵌入式、网络、电子、答辩等）推荐当前可借的设备组合。",
                "recommend", Arrays.asList("做嵌入式实验需要什么设备", "网络实验要哪些设备")));
        register(new EqAiTool("equipment.inventory", "设备可借量查询",
                "按设备名或别名查询单类设备的可借数量、总量、位置与状态。",
                "equipment", Arrays.asList("示波器还有几台能借", "联想台式机可借多少台")));
        register(new EqAiTool("equipment.alternative", "同类替代推荐",
                "针对指定设备，推荐同分类下当前可借、状态正常的其他同类设备。",
                "alternative", Arrays.asList("台式机有没有平替", "借完了还能借什么同类设备")));
        register(new EqAiTool("faq.rules", "制度规则问答",
                "基于规则知识库回答借用、场地、耗材、资产、维修等制度流程问题。",
                "faq", Arrays.asList("借用流程是什么", "设备坏了怎么报修")));
        register(new EqAiTool("assistant.fallback", "未匹配兜底",
                "问题未命中任何工具或规则时给出兜底引导，提示可提问的方向。",
                "fallback", Arrays.asList("今天天气怎么样", "帮我写个课程设计")));
    }

    private static void register(EqAiTool tool) {
        TOOLS.add(tool);
        INTENT_TO_NAME.put(tool.getIntent(), tool.getName());
    }

    private EqAiToolRegistry() {
    }

    /** 全部工具（只读视图，顺序固定） */
    public static List<EqAiTool> all() {
        return Collections.unmodifiableList(TOOLS);
    }

    /** 工具总数 */
    public static int total() {
        return TOOLS.size();
    }

    /**
     * 按内部意图查找工具；未登记的意图（unknown/empty 等）回退到兜底工具。
     */
    public static EqAiTool byIntent(String intent) {
        String name = INTENT_TO_NAME.get(intent);
        if (name == null) {
            name = "assistant.fallback";
        }
        for (EqAiTool t : TOOLS) {
            if (t.getName().equals(name)) {
                return t;
            }
        }
        return TOOLS.get(TOOLS.size() - 1);
    }
}
