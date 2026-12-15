package org.jeecg.modules.eqstocktake;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.jeecg.modules.eqstocktake.entity.EqStocktake;
import org.jeecg.modules.eqstocktake.entity.EqStocktakeItem;
import org.jeecg.modules.eqstocktake.mapper.EqStocktakeItemMapper;
import org.jeecg.modules.eqstocktake.mapper.EqStocktakeMapper;
import org.jeecg.modules.eqstocktake.service.impl.EqStocktakeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 盘点完成时，盘亏不能把设备总量压到在借数量以下；所有写入必须在设备行锁内完成。
 */
class EqStocktakeServiceFinishTest {

    private EqStocktakeServiceImpl service;
    private EqStocktakeMapper stocktakeMapper;
    private EqStocktakeItemMapper itemMapper;
    private IEqEquipmentService equipmentService;
    private IEqApplyService applyService;
    private EqStateLogService stateLogService;
    private EqAuditLogService auditLogService;
    private EqStockLedgerService stockLedgerService;

    @BeforeEach
    void setUp() {
        stocktakeMapper = mock(EqStocktakeMapper.class);
        itemMapper = mock(EqStocktakeItemMapper.class);
        equipmentService = mock(IEqEquipmentService.class);
        applyService = mock(IEqApplyService.class);
        stateLogService = mock(EqStateLogService.class);
        auditLogService = mock(EqAuditLogService.class);
        stockLedgerService = mock(EqStockLedgerService.class);
        service = new EqStocktakeServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", stocktakeMapper);
        ReflectionTestUtils.setField(service, "stocktakeMapper", stocktakeMapper);
        ReflectionTestUtils.setField(service, "itemMapper", itemMapper);
        ReflectionTestUtils.setField(service, "equipmentService", equipmentService);
        ReflectionTestUtils.setField(service, "eqApplyService", applyService);
        ReflectionTestUtils.setField(service, "stateLogService", stateLogService);
        ReflectionTestUtils.setField(service, "auditLogService", auditLogService);
        ReflectionTestUtils.setField(service, "stockLedgerService", stockLedgerService);
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        user.setUsername("eqadmin");
        user.setRealname("设备管理员");
        return user;
    }

    private EqStocktake task() {
        EqStocktake task = new EqStocktake();
        task.setId("s1");
        task.setStatus("0");
        return task;
    }

    private EqStocktakeItem item(int actualNum, int bookNum) {
        EqStocktakeItem item = new EqStocktakeItem();
        item.setId("i1");
        item.setStocktakeId("s1");
        item.setEquipmentId("e1");
        item.setEquipmentName("示波器");
        item.setActualNum(actualNum);
        item.setBookNum(bookNum);
        item.setDiffNum(actualNum - bookNum);
        item.setResult(actualNum == bookNum ? "1" : (actualNum > bookNum ? "2" : "3"));
        return item;
    }

    private EqEquipment equipment(int totalNum) {
        EqEquipment equipment = new EqEquipment();
        equipment.setId("e1");
        equipment.setEquipmentName("示波器");
        equipment.setTotalNum(totalNum);
        equipment.setStatus("1");
        return equipment;
    }

    @Test
    @DisplayName("有未录入项时拒绝完成，不锁设备也不调库存")
    void rejectsUncheckedItem() {
        when(stocktakeMapper.selectById("s1")).thenReturn(task());
        EqStocktakeItem unchecked = item(0, 10);
        unchecked.setResult("0");
        when(itemMapper.selectList(any())).thenReturn(Collections.singletonList(unchecked));

        assertThrows(JeecgBootException.class, () -> service.finish("s1", user()));
        verify(equipmentService, never()).lockAndGet(anyString());
        verify(itemMapper, never()).adjustTotal(anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("盘亏 5 台、总量 10、在借 8 时拒绝完成")
    void rejectsLossBelowOnLoan() {
        when(stocktakeMapper.selectById("s1")).thenReturn(task());
        when(itemMapper.selectList(any())).thenReturn(Collections.singletonList(item(5, 10)));
        when(equipmentService.lockAndGet("e1")).thenReturn(equipment(10));
        when(applyService.countOnLoan("e1")).thenReturn(8);

        JeecgBootException ex = assertThrows(JeecgBootException.class, () -> service.finish("s1", user()));
        assertTrue(ex.getMessage().contains("低于当前在借 8 台"));
        verify(itemMapper, never()).adjustTotal(anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("盘亏 2 台、总量 10、在借 8 时允许完成")
    void allowsLossWithinAvailable() {
        when(stocktakeMapper.selectById("s1")).thenReturn(task());
        when(itemMapper.selectList(any())).thenReturn(Collections.singletonList(item(8, 10)));
        when(equipmentService.lockAndGet("e1")).thenReturn(equipment(10));
        when(applyService.countOnLoan("e1")).thenReturn(8);
        when(itemMapper.adjustTotal("e1", -2, 8)).thenReturn(1);
        when(stocktakeMapper.casFinish(any())).thenReturn(1);

        service.finish("s1", user());
        verify(itemMapper).adjustTotal("e1", -2, 8);
        verify(stocktakeMapper).casFinish(any());
    }

    @Test
    @DisplayName("任务已被并发完成时 CAS 失败，库存调整随事务回滚")
    void rejectsWhenTaskAlreadyFinishedByAnotherRequest() {
        when(stocktakeMapper.selectById("s1")).thenReturn(task());
        when(itemMapper.selectList(any())).thenReturn(Collections.singletonList(item(8, 10)));
        when(equipmentService.lockAndGet("e1")).thenReturn(equipment(10));
        when(applyService.countOnLoan("e1")).thenReturn(8);
        when(itemMapper.adjustTotal("e1", -2, 8)).thenReturn(1);
        when(stocktakeMapper.casFinish(any())).thenReturn(0);

        assertThrows(JeecgBootException.class, () -> service.finish("s1", user()));
        verify(stocktakeMapper).casFinish(any());
    }
}
