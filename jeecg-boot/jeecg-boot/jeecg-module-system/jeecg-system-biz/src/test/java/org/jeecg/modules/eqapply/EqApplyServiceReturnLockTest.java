package org.jeecg.modules.eqapply;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.entity.EqApply;
import org.jeecg.modules.eqapply.mapper.EqApplyMapper;
import org.jeecg.modules.eqapply.mapper.EqRoleRuleMapper;
import org.jeecg.modules.eqapply.service.impl.EqApplyServiceImpl;
import org.jeecg.modules.eqequipment.mapper.EqEquipmentMapper;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqReservationService;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.jeecg.modules.eqrecord.mapper.EqRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 归还必须先锁设备行，再 CAS 申请状态，保证与报废/盘点/借出串行。
 */
class EqApplyServiceReturnLockTest {

    private EqApplyServiceImpl service;
    private EqApplyMapper applyMapper;
    private EqEquipmentMapper equipmentMapper;
    private EqRecordMapper recordMapper;

    @BeforeEach
    void setUp() {
        applyMapper = mock(EqApplyMapper.class);
        equipmentMapper = mock(EqEquipmentMapper.class);
        recordMapper = mock(EqRecordMapper.class);
        service = new EqApplyServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", applyMapper);
        ReflectionTestUtils.setField(service, "applyMapper", applyMapper);
        ReflectionTestUtils.setField(service, "equipmentMapper", equipmentMapper);
        ReflectionTestUtils.setField(service, "recordMapper", recordMapper);
        ReflectionTestUtils.setField(service, "noticeMapper", mock(EqNoticeMapper.class));
        ReflectionTestUtils.setField(service, "roleRuleMapper", mock(EqRoleRuleMapper.class));
        ReflectionTestUtils.setField(service, "stateLogService", mock(EqStateLogService.class));
        ReflectionTestUtils.setField(service, "auditLogService", mock(EqAuditLogService.class));
        ReflectionTestUtils.setField(service, "stockLedgerService", mock(EqStockLedgerService.class));
        ReflectionTestUtils.setField(service, "reservationService", mock(EqReservationService.class));
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        user.setUsername("eqadmin");
        user.setRealname("设备管理员");
        return user;
    }

    private EqApply lentApply() {
        EqApply apply = new EqApply();
        apply.setId("a1");
        apply.setEquipmentId("e1");
        apply.setStatus("3");
        apply.setNum(1);
        apply.setEndTime(new Date(System.currentTimeMillis() + 86400000L));
        return apply;
    }

    @Test
    @DisplayName("归还先锁设备行，再 CAS 状态")
    void locksEquipmentBeforeCas() {
        when(applyMapper.selectById("a1")).thenReturn(lentApply());
        when(equipmentMapper.lockById("e1")).thenReturn("e1");
        when(applyMapper.casStatus("a1", "3", "4", "eqadmin")).thenReturn(1);
        when(recordMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(equipmentMapper.restoreStock("e1", 1)).thenReturn(1);

        service.returnBack("a1", null, user());

        InOrder order = inOrder(equipmentMapper, applyMapper);
        order.verify(equipmentMapper).lockById("e1");
        order.verify(applyMapper).casStatus("a1", "3", "4", "eqadmin");
    }

    @Test
    @DisplayName("设备不存在时先锁失败，不能再改状态")
    void rejectsReturnWhenEquipmentMissing() {
        when(applyMapper.selectById("a1")).thenReturn(lentApply());
        when(equipmentMapper.lockById("e1")).thenReturn(null);

        assertThrows(JeecgBootException.class, () -> service.returnBack("a1", null, user()));
        verify(applyMapper, never()).casStatus(anyString(), anyString(), anyString(), anyString());
        verify(equipmentMapper, never()).restoreStock(anyString(), any());
    }
}
