package org.jeecg.modules.eqdisposal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqdisposal.entity.EqDisposal;
import org.jeecg.modules.eqdisposal.mapper.EqDisposalMapper;
import org.jeecg.modules.eqdisposal.service.impl.EqDisposalServiceImpl;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 报废处置不能把总量降到在借数以下。
 */
class EqDisposalServiceDisposeTest {

    private EqDisposalServiceImpl service;
    private EqDisposalMapper disposalMapper;
    private IEqEquipmentService equipmentService;
    private IEqApplyService applyService;

    @BeforeEach
    void setUp() {
        disposalMapper = mock(EqDisposalMapper.class);
        equipmentService = mock(IEqEquipmentService.class);
        applyService = mock(IEqApplyService.class);
        service = new EqDisposalServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", disposalMapper);
        ReflectionTestUtils.setField(service, "disposalMapper", disposalMapper);
        ReflectionTestUtils.setField(service, "equipmentService", equipmentService);
        ReflectionTestUtils.setField(service, "eqApplyService", applyService);
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        user.setUsername("eqadmin");
        user.setRealname("设备管理员");
        return user;
    }

    @Test
    @DisplayName("总量 10、在借 8 时处置 5 台应被拒绝")
    void rejectsDisposeOverDisposable() {
        EqDisposal disposal = new EqDisposal();
        disposal.setId("d1");
        disposal.setEquipmentId("e1");
        disposal.setNum(5);
        disposal.setStatus("1");
        when(disposalMapper.selectById("d1")).thenReturn(disposal);

        EqEquipment equipment = new EqEquipment();
        equipment.setId("e1");
        equipment.setTotalNum(10);
        equipment.setStatus("1");
        when(equipmentService.getById("e1")).thenReturn(equipment);
        when(applyService.countOnLoan("e1")).thenReturn(8);

        JeecgBootException ex = assertThrows(JeecgBootException.class,
                () -> service.dispose("d1", user()));
        assertTrue(ex.getMessage().contains("最多可处置 2 台"));
        verify(disposalMapper, never()).deductTotal(anyString(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("总量 10、在借 8 时处置 2 台允许")
    void allowsDisposeWithinDisposable() {
        EqDisposal disposal = new EqDisposal();
        disposal.setId("d1");
        disposal.setEquipmentId("e1");
        disposal.setNum(2);
        disposal.setStatus("1");
        when(disposalMapper.selectById("d1")).thenReturn(disposal);

        EqEquipment equipment = new EqEquipment();
        equipment.setId("e1");
        equipment.setTotalNum(10);
        equipment.setStatus("1");
        when(equipmentService.getById("e1")).thenReturn(equipment);
        when(applyService.countOnLoan("e1")).thenReturn(8);
        when(disposalMapper.deductTotal("e1", 2, 8)).thenReturn(1);

        service.dispose("d1", user());
        verify(disposalMapper).deductTotal("e1", 2, 8);
    }
}
