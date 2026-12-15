package org.jeecg.modules.eqbooking;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqbooking.mapper.EqBookingMapper;
import org.jeecg.modules.eqbooking.service.impl.EqBookingServiceImpl;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqReservationService;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.jeecg.modules.eqroom.mapper.EqRoomMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EqBookingServiceStatusTest {

    private EqBookingServiceImpl service;
    private EqBookingMapper bookingMapper;
    private EqStateLogService stateLogService;

    @BeforeEach
    void setUp() {
        bookingMapper = mock(EqBookingMapper.class);
        stateLogService = mock(EqStateLogService.class);
        service = new EqBookingServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", bookingMapper);
        ReflectionTestUtils.setField(service, "bookingMapper", bookingMapper);
        ReflectionTestUtils.setField(service, "roomMapper", mock(EqRoomMapper.class));
        ReflectionTestUtils.setField(service, "noticeMapper", mock(EqNoticeMapper.class));
        ReflectionTestUtils.setField(service, "stateLogService", stateLogService);
        ReflectionTestUtils.setField(service, "auditLogService", mock(EqAuditLogService.class));
        ReflectionTestUtils.setField(service, "reservationService", mock(EqReservationService.class));
    }

    @Test
    @DisplayName("审核用待审核状态做 CAS，成功后才写状态日志")
    void approveCasWins() {
        when(bookingMapper.selectById("b1")).thenReturn(booking("0"));
        when(bookingMapper.update(any(EqBooking.class), any())).thenReturn(1);

        service.approve("b1", true, "ok", user());

        verify(stateLogService).record(eq("BOOKING"), eq("b1"), eq("0"), eq("APPROVE"),
                eq("1"), any(LoginUser.class), any());
    }

    @Test
    @DisplayName("状态已被并发改变时拒绝，不写状态日志")
    void approveCasLoses() {
        when(bookingMapper.selectById("b1")).thenReturn(booking("0"));
        when(bookingMapper.update(any(EqBooking.class), any())).thenReturn(0);

        assertThrows(JeecgBootException.class, () -> service.approve("b1", true, "ok", user()));
        verify(stateLogService, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    private EqBooking booking(String status) {
        EqBooking booking = new EqBooking();
        booking.setId("b1");
        booking.setStatus(status);
        booking.setRoomId("r1");
        booking.setApplicantId("u1");
        booking.setStartTime(new Date());
        booking.setEndTime(new Date(System.currentTimeMillis() + 3600_000));
        return booking;
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u2");
        user.setUsername("approver");
        user.setRealname("审批人");
        return user;
    }
}
