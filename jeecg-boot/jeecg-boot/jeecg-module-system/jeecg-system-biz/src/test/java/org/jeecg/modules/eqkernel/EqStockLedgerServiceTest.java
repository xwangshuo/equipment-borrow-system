package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.mapper.EqEquipmentMapper;
import org.jeecg.modules.eqkernel.entity.EqStockLedger;
import org.jeecg.modules.eqkernel.mapper.EqStockLedgerMapper;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

class EqStockLedgerServiceTest {

    private EqStockLedgerService service;
    private EqStockLedgerMapper ledgerMapper;
    private EqEquipmentMapper equipmentMapper;

    @BeforeEach
    void setUp() {
        ledgerMapper = mock(EqStockLedgerMapper.class);
        equipmentMapper = mock(EqEquipmentMapper.class);
        service = new EqStockLedgerService();
        ReflectionTestUtils.setField(service, "ledgerMapper", ledgerMapper);
        ReflectionTestUtils.setField(service, "equipmentMapper", equipmentMapper);
    }

    @Test
    @DisplayName("按锁内 before 与写后 after 记录真实库存变化")
    void recordsActualDelta() {
        EqEquipment before = equipment(10, 5);
        when(equipmentMapper.selectById("e1")).thenReturn(equipment(10, 3));

        service.recordChange("e1", "BORROW_OUT", "APPLY", "a1", user(), before, "t1");

        ArgumentCaptor<EqStockLedger> captor = ArgumentCaptor.forClass(EqStockLedger.class);
        verify(ledgerMapper, times(2)).insert(captor.capture());
        List<EqStockLedger> ledgers = captor.getAllValues();
        EqStockLedger ledger = ledgers.stream()
                .filter(item -> "BORROW_OUT".equals(item.getMovementType()))
                .findFirst().orElseThrow();
        assertEquals(0, ledger.getTotalDelta());
        assertEquals(-2, ledger.getAvailableDelta());
        assertEquals(5, ledger.getBeforeAvailable());
        assertEquals(3, ledger.getAfterAvailable());
        assertEquals("BORROW_OUT", ledger.getMovementType());
        assertEquals("INIT", ledgers.get(0).getMovementType());
    }

    @Test
    @DisplayName("同一业务动作重复写凭证被唯一键忽略")
    void ignoresDuplicateLedger() {
        when(equipmentMapper.selectById("e1")).thenReturn(equipment(10, 3));
        when(ledgerMapper.insert(any(EqStockLedger.class))).thenThrow(new DuplicateKeyException("dup"));

        assertDoesNotThrow(() -> service.recordChange(
                "e1", "BORROW_OUT", "APPLY", "a1", user(), equipment(10, 5), "t1"));
    }

    private EqEquipment equipment(int total, int available) {
        EqEquipment equipment = new EqEquipment();
        equipment.setId("e1");
        equipment.setTotalNum(total);
        equipment.setAvailableNum(available);
        return equipment;
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        user.setUsername("tester");
        return user;
    }
}
