package org.jeecg.modules.eqai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.jeecg.modules.eqai.tool.EqAiTool;
import org.jeecg.modules.eqai.tool.EqAiToolRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 工具注册表纯规则单测：不启动 Spring、不连数据库。
 * 校验 11 个工具的清单、字段完整性与意图映射。
 */
class EqAiToolRegistryTest {

    @Test
    @DisplayName("注册表共 11 个工具，名称与蓝图 3.1 严格一致")
    void registersElevenTools() {
        List<EqAiTool> tools = EqAiToolRegistry.all();
        assertEquals(11, tools.size());
        assertEquals(11, EqAiToolRegistry.total());

        List<String> names = tools.stream().map(EqAiTool::getName).collect(Collectors.toList());
        assertEquals(List.of(
                "assistant.greeting", "platform.stats", "todo.pending", "stock.low",
                "room.availability", "consumable.stock", "scene.recommend", "equipment.inventory",
                "equipment.alternative", "faq.rules", "assistant.fallback"), names);
    }

    @Test
    @DisplayName("每个工具字段完整：中文标签/描述/意图非空，示例 2-3 条，只读恒为 true")
    void toolFieldsComplete() {
        for (EqAiTool t : EqAiToolRegistry.all()) {
            assertNotNull(t.getName());
            assertTrue(!t.getLabel().isEmpty(), t.getName() + " 缺少中文标签");
            assertTrue(!t.getDescription().isEmpty(), t.getName() + " 缺少描述");
            assertTrue(!t.getIntent().isEmpty(), t.getName() + " 缺少意图");
            assertNotNull(t.getSamples());
            assertTrue(t.getSamples().size() >= 2 && t.getSamples().size() <= 3,
                    t.getName() + " 示例问法应为 2-3 条");
            assertTrue(t.getSamples().stream().noneMatch(String::isEmpty));
            assertEquals(Boolean.TRUE, t.getReadOnly());
        }
    }

    @Test
    @DisplayName("意图与工具名一一对应，未登记意图回退兜底工具")
    void byIntentMapping() {
        assertEquals("assistant.greeting", EqAiToolRegistry.byIntent("greeting").getName());
        assertEquals("platform.stats", EqAiToolRegistry.byIntent("stats").getName());
        assertEquals("todo.pending", EqAiToolRegistry.byIntent("todo").getName());
        assertEquals("stock.low", EqAiToolRegistry.byIntent("lowstock").getName());
        assertEquals("room.availability", EqAiToolRegistry.byIntent("room").getName());
        assertEquals("consumable.stock", EqAiToolRegistry.byIntent("consumable").getName());
        assertEquals("scene.recommend", EqAiToolRegistry.byIntent("recommend").getName());
        assertEquals("equipment.inventory", EqAiToolRegistry.byIntent("equipment").getName());
        assertEquals("equipment.alternative", EqAiToolRegistry.byIntent("alternative").getName());
        assertEquals("faq.rules", EqAiToolRegistry.byIntent("faq").getName());
        assertEquals("assistant.fallback", EqAiToolRegistry.byIntent("fallback").getName());
        assertEquals("assistant.fallback", EqAiToolRegistry.byIntent("unknown").getName());
        assertEquals("assistant.fallback", EqAiToolRegistry.byIntent("empty").getName());
        assertEquals("assistant.fallback", EqAiToolRegistry.byIntent(null).getName());
    }

    @Test
    @DisplayName("注册表按蓝图 intent 列给出 11 个意图键")
    void intentsMatchBlueprint() {
        Map<String, EqAiTool> byIntent = EqAiToolRegistry.all().stream()
                .collect(Collectors.toMap(EqAiTool::getIntent, t -> t));
        assertEquals(11, byIntent.size());
        assertTrue(byIntent.containsKey("greeting"));
        assertTrue(byIntent.containsKey("lowstock"));
        assertTrue(byIntent.containsKey("alternative"));
        assertTrue(byIntent.containsKey("fallback"));
    }
}
