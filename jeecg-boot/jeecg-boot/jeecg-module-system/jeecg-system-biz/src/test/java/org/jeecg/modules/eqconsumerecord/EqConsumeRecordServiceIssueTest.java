package org.jeecg.modules.eqconsumerecord;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqconsumable.mapper.EqConsumableMapper;
import org.jeecg.modules.eqconsumerecord.entity.EqConsumeRecord;
import org.jeecg.modules.eqconsumerecord.mapper.EqConsumeRecordMapper;
import org.jeecg.modules.eqconsumerecord.service.impl.EqConsumeRecordServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 耗材发放的并发/幂等保护：状态条件更新失败时不能扣库存。
 */
class EqConsumeRecordServiceIssueTest {

    private EqConsumeRecordServiceImpl service;
    private EqConsumeRecordMapper recordMapper;
    private EqConsumableMapper consumableMapper;

    @BeforeEach
    void setUp() {
        recordMapper = mock(EqConsumeRecordMapper.class);
        consumableMapper = mock(EqConsumableMapper.class);
        service = new EqConsumeRecordServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", recordMapper);
        ReflectionTestUtils.setField(service, "consumableMapper", consumableMapper);
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        user.setUsername("eqkeeper");
        user.setRealname("保管员");
        user.setOrgCode("H01A01A02A01");
        return user;
    }

    private EqConsumeRecord pendingRecord() {
        EqConsumeRecord record = new EqConsumeRecord();
        record.setId("rec1");
        record.setConsumableId("con1");
        record.setNum(2);
        record.setStatus("0");
        return record;
    }

    @Test
    @DisplayName("重复发放：CAS 改状态失败时整体回滚，不能再扣一次库存")
    void issueDoesNotDeductTwice() {
        when(recordMapper.selectById("rec1")).thenReturn(pendingRecord());
        when(consumableMapper.lockById("con1")).thenReturn("con1");
        when(recordMapper.casIssue(eq("rec1"), anyString(), any(Date.class), anyString(), any(Date.class)))
                .thenReturn(0);

        JeecgBootException ex = assertThrows(JeecgBootException.class,
                () -> service.issue("rec1", user()));
        assertTrue(ex.getMessage().contains("单据状态已变更"));
        verify(consumableMapper, never()).deductStock(anyString(), anyInt());
    }

    @Test
    @DisplayName("库存不足：CAS 成功后扣减失败，抛出库存不足")
    void issueFailsWhenStockNotEnough() {
        when(recordMapper.selectById("rec1")).thenReturn(pendingRecord());
        when(consumableMapper.lockById("con1")).thenReturn("con1");
        when(recordMapper.casIssue(eq("rec1"), anyString(), any(Date.class), anyString(), any(Date.class)))
                .thenReturn(1);
        when(consumableMapper.deductStock("con1", 2)).thenReturn(0);

        JeecgBootException ex = assertThrows(JeecgBootException.class,
                () -> service.issue("rec1", user()));
        assertTrue(ex.getMessage().contains("库存不足"));
    }

    @Test
    @DisplayName("正常发放：状态改一次、库存扣一次")
    void issueSuccess() {
        when(recordMapper.selectById("rec1")).thenReturn(pendingRecord());
        when(consumableMapper.lockById("con1")).thenReturn("con1");
        when(recordMapper.casIssue(eq("rec1"), anyString(), any(Date.class), anyString(), any(Date.class)))
                .thenReturn(1);
        when(consumableMapper.deductStock("con1", 2)).thenReturn(1);

        assertDoesNotThrow(() -> service.issue("rec1", user()));
        verify(consumableMapper).deductStock("con1", 2);
    }

    @Test
    @DisplayName("重复退回：CAS 改状态失败时不能再回补库存")
    void returnBackDoesNotRestoreTwice() {
        EqConsumeRecord issued = pendingRecord();
        issued.setStatus("1");
        when(recordMapper.selectById("rec1")).thenReturn(issued);
        when(recordMapper.casReturn(eq("rec1"), anyString(), any(Date.class))).thenReturn(0);

        JeecgBootException ex = assertThrows(JeecgBootException.class,
                () -> service.returnBack("rec1", user()));
        assertTrue(ex.getMessage().contains("单据状态已变更"));
        verify(consumableMapper, never()).restoreStock(anyString(), anyInt());
    }
}
