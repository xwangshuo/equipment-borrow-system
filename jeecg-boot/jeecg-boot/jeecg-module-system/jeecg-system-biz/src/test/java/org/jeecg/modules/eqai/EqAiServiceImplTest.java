package org.jeecg.modules.eqai;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.jeecg.modules.eqbooking.service.IEqBookingService;
import org.jeecg.modules.eqconsumable.service.IEqConsumableService;
import org.jeecg.modules.eqconsumerecord.service.IEqConsumeRecordService;
import org.jeecg.modules.eqdisposal.service.IEqDisposalService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.equipment.entity.EqCategory;
import org.jeecg.modules.equipment.service.IEqCategoryService;
import org.jeecg.modules.eqroom.service.IEqRoomService;
import org.jeecg.modules.eqtransfer.service.IEqTransferService;
import org.jeecg.modules.eqai.mapper.EqAiFaqMapper;
import org.jeecg.modules.eqai.service.impl.EqAiServiceImpl;
import org.jeecg.modules.eqai.tool.EqAiTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 智能助手服务单测：Mockito 打桩现有 service/mapper，不启动 Spring、不连数据库。
 * 覆盖：工具轨迹回填、alternative 路由（有同类 / 无同类 / 识别不出回退）、tools 与 eval 结构。
 */
class EqAiServiceImplTest {

    private EqAiServiceImpl service;
    private IEqEquipmentService equipmentService;
    private IEqCategoryService categoryService;
    private EqAiFaqMapper faqMapper;

    @BeforeEach
    void setUp() {
        service = new EqAiServiceImpl();
        equipmentService = mock(IEqEquipmentService.class);
        IEqRoomService roomService = mock(IEqRoomService.class);
        IEqBookingService bookingService = mock(IEqBookingService.class);
        IEqConsumableService consumableService = mock(IEqConsumableService.class);
        IEqConsumeRecordService consumeRecordService = mock(IEqConsumeRecordService.class);
        IEqTransferService transferService = mock(IEqTransferService.class);
        IEqDisposalService disposalService = mock(IEqDisposalService.class);
        categoryService = mock(IEqCategoryService.class);
        faqMapper = mock(EqAiFaqMapper.class);

        ReflectionTestUtils.setField(service, "equipmentService", equipmentService);
        ReflectionTestUtils.setField(service, "roomService", roomService);
        ReflectionTestUtils.setField(service, "bookingService", bookingService);
        ReflectionTestUtils.setField(service, "consumableService", consumableService);
        ReflectionTestUtils.setField(service, "consumeRecordService", consumeRecordService);
        ReflectionTestUtils.setField(service, "transferService", transferService);
        ReflectionTestUtils.setField(service, "disposalService", disposalService);
        ReflectionTestUtils.setField(service, "faqMapper", faqMapper);
        ReflectionTestUtils.setField(service, "categoryService", categoryService);

        when(equipmentService.list(any(QueryWrapper.class))).thenReturn(equipmentList());
        when(categoryService.list()).thenReturn(categoryList());
        when(faqMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(consumableService.list(any(QueryWrapper.class))).thenReturn(Collections.emptyList());
        when(consumableService.listLowStock()).thenReturn(Collections.emptyList());
        when(roomService.list(any(QueryWrapper.class))).thenReturn(Collections.emptyList());
    }

    private EqEquipment eq(String id, String name, String cat, int total, int avail, String status) {
        EqEquipment e = new EqEquipment();
        e.setId(id);
        e.setEquipmentName(name);
        e.setCategoryId(cat);
        e.setTotalNum(total);
        e.setAvailableNum(avail);
        e.setStatus(status);
        e.setLocation("实验楼 B203");
        return e;
    }

    private List<EqEquipment> equipmentList() {
        List<EqEquipment> list = new ArrayList<>();
        list.add(eq("eq-001", "联想台式机", "cate-001", 10, 8, "1"));
        list.add(eq("eq-007", "树莓派实验套件", "cate-001", 12, 9, "1"));
        list.add(eq("eq-002", "数字示波器", "cate-002", 5, 4, "1"));
        list.add(eq("eq-006", "数字万用表", "cate-002", 8, 0, "2"));
        list.add(eq("eq-009", "3D 打印机", "cate-005", 3, 0, "2"));
        return list;
    }

    private List<EqCategory> categoryList() {
        EqCategory c1 = new EqCategory();
        c1.setId("cate-001");
        c1.setCategoryName("计算机类");
        EqCategory c2 = new EqCategory();
        c2.setId("cate-002");
        c2.setCategoryName("电子仪器");
        EqCategory c5 = new EqCategory();
        c5.setId("cate-005");
        c5.setCategoryName("实验工具");
        return Arrays.asList(c1, c2, c5);
    }

    @Test
    @DisplayName("问候：intent=greeting，响应保留原字段并回填工具轨迹与真实耗时")
    void greetingAttachesTool() {
        Map<String, Object> res = service.ask("你好，你能做什么", null);
        assertEquals("greeting", res.get("intent"));
        assertNotNull(res.get("answer"));
        assertNotNull(res.get("items"));
        assertNotNull(res.get("suggestions"));

        Object toolObj = res.get("tool");
        assertTrue(toolObj instanceof Map);
        @SuppressWarnings("unchecked")
        Map<String, Object> tool = (Map<String, Object>) toolObj;
        assertEquals("assistant.greeting", tool.get("name"));
        assertEquals("问候与能力介绍", tool.get("label"));
        assertNotNull(tool.get("description"));
        assertEquals(Boolean.TRUE, tool.get("readOnly"));
        assertTrue(((Number) tool.get("elapsedMs")).longValue() >= 0);
    }

    @Test
    @DisplayName("同类替代：识别台式机别名，返回同分类可借的树莓派实验套件")
    void alternativeFindsSameCategory() {
        Map<String, Object> res = service.ask("台式机有没有平替设备", null);
        assertEquals("alternative", res.get("intent"));
        String answer = String.valueOf(res.get("answer"));
        assertTrue(answer.contains("联想台式机"));
        assertTrue(answer.contains("可替代"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertEquals(1, items.size());
        assertEquals("树莓派实验套件", items.get(0).get("title"));
        assertEquals("可替代", items.get(0).get("tag"));
        assertEquals("ok", items.get(0).get("tone"));

        @SuppressWarnings("unchecked")
        Map<String, Object> tool = (Map<String, Object>) res.get("tool");
        assertEquals("equipment.alternative", tool.get("name"));
    }

    @Test
    @DisplayName("同类替代：同分类无其他可借设备时明确告知并给建议")
    void alternativeEmptyGivesAdvice() {
        Map<String, Object> res = service.ask("3d 设备有没有平替", null);
        assertEquals("alternative", res.get("intent"));
        String answer = String.valueOf(res.get("answer"));
        assertTrue(answer.contains("暂无其他可借"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) res.get("items");
        assertTrue(items.isEmpty());
    }

    @Test
    @DisplayName("同类替代：识别不出设备时回退规则知识库，FAQ 未命中再走兜底")
    void alternativeUnknownFallsBack() {
        Map<String, Object> res = service.ask("量子计算机有没有平替", null);
        assertEquals("fallback", res.get("intent"));
        @SuppressWarnings("unchecked")
        Map<String, Object> tool = (Map<String, Object>) res.get("tool");
        assertEquals("assistant.fallback", tool.get("name"));
    }

    @Test
    @DisplayName("tools 接口返回 11 个工具的注册表结构")
    void toolsRegistry() {
        Map<String, Object> res = service.tools();
        assertEquals(11, res.get("total"));
        @SuppressWarnings("unchecked")
        List<EqAiTool> tools = (List<EqAiTool>) res.get("tools");
        assertEquals(11, tools.size());
        for (EqAiTool t : tools) {
            assertNotNull(t.getName());
            assertNotNull(t.getLabel());
            assertNotNull(t.getDescription());
            assertNotNull(t.getIntent());
            assertNotNull(t.getSamples());
            assertEquals(Boolean.TRUE, t.getReadOnly());
        }
    }

    @Test
    @DisplayName("eval 接口跑满 12 条用例，返回结构与通过率口径一致")
    void evalStructure() {
        Map<String, Object> res = service.eval();
        assertEquals(12, res.get("total"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> cases = (List<Map<String, Object>>) res.get("cases");
        assertEquals(12, cases.size());

        int passed = 0;
        for (Map<String, Object> c : cases) {
            assertNotNull(c.get("question"));
            assertNotNull(c.get("expectedIntent"));
            assertNotNull(c.get("actualIntent"));
            assertNotNull(c.get("pass"));
            assertNotNull(c.get("ms"));
            assertTrue(((Number) c.get("ms")).longValue() >= 0);
            if (Boolean.TRUE.equals(c.get("pass"))) {
                passed++;
                assertEquals(c.get("expectedIntent"), c.get("actualIntent"));
            }
        }
        assertEquals(passed, res.get("passed"));
        double accuracy = Math.round(passed * 100.0 / 12.0 * 100.0) / 100.0;
        assertEquals(accuracy, (Double) res.get("accuracy"), 1e-6);
        assertNotNull(res.get("avgMs"));
        assertNotNull(res.get("generatedAt"));
        assertFalse(String.valueOf(res.get("generatedAt")).isEmpty());
    }
}
