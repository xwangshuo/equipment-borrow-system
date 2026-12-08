package org.jeecg.modules.eqbooking;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqbooking.mapper.EqBookingMapper;
import org.jeecg.modules.eqbooking.service.impl.EqBookingServiceImpl;
import org.jeecg.modules.eqroom.mapper.EqRoomMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 场地预约单次时长边界：12 小时 30 分必须被拦截，12 小时整放行。
 */
class EqBookingServiceDurationTest {

    private EqBookingServiceImpl service;
    private EqBookingMapper bookingMapper;
    private EqRoomMapper roomMapper;

    @BeforeEach
    void setUp() {
        bookingMapper = mock(EqBookingMapper.class);
        roomMapper = mock(EqRoomMapper.class);
        service = new EqBookingServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", bookingMapper);
        ReflectionTestUtils.setField(service, "bookingMapper", bookingMapper);
        ReflectionTestUtils.setField(service, "roomMapper", roomMapper);
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        user.setUsername("eqstudent");
        user.setRealname("王浩然");
        user.setOrgCode("H01A01A02A01");
        return user;
    }

    private EqBooking bookingOfTomorrow(LocalTime endTime) {
        LocalDate day = LocalDate.now().plusDays(1);
        Date start = Date.from(LocalDateTime.of(day, LocalTime.of(8, 0))
                .atZone(ZoneId.systemDefault()).toInstant());
        Date end = Date.from(LocalDateTime.of(day, endTime)
                .atZone(ZoneId.systemDefault()).toInstant());
        EqBooking booking = new EqBooking();
        booking.setRoomId("room1");
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setNumPeople(2);
        return booking;
    }

    @Test
    @DisplayName("12 小时 30 分的预约被拒绝")
    void rejectsTwelveHoursThirtyMinutes() {
        JeecgBootException ex = assertThrows(JeecgBootException.class,
                () -> service.submit(bookingOfTomorrow(LocalTime.of(20, 30)), user()));
        assertTrue(ex.getMessage().contains("12 小时"));
    }

    @Test
    @DisplayName("12 小时整通过时长校验（后续因场地不存在被拦，说明时长本身已放行）")
    void allowsExactlyTwelveHours() {
        when(bookingMapper.lockRoom("room1")).thenReturn(null);
        JeecgBootException ex = assertThrows(JeecgBootException.class,
                () -> service.submit(bookingOfTomorrow(LocalTime.of(20, 0)), user()));
        assertTrue(ex.getMessage().contains("场地不存在"), "12 小时整不应被时长规则拦截");
    }
}
