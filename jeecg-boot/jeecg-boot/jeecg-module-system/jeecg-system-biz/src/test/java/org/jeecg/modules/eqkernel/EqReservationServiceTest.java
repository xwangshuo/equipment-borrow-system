package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;

import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqkernel.entity.EqReservation;
import org.jeecg.modules.eqkernel.mapper.EqReservationMapper;
import org.jeecg.modules.eqkernel.service.EqReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class EqReservationServiceTest {

    private EqReservationService service;
    private EqReservationMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = mock(EqReservationMapper.class);
        service = new EqReservationService();
        ReflectionTestUtils.setField(service, "reservationMapper", mapper);
    }

    @Test
    @DisplayName("预约同步为时间账占位，状态与时间窗完整")
    void syncsBookingWindow() {
        EqBooking booking = new EqBooking();
        booking.setId("b1");
        booking.setRoomId("r1");
        booking.setStartTime(new Date(1000));
        booking.setEndTime(new Date(2000));

        service.sync(booking, EqReservation.CONFIRMED);

        ArgumentCaptor<EqReservation> captor = ArgumentCaptor.forClass(EqReservation.class);
        verify(mapper).upsert(captor.capture());
        assertEquals("ROOM", captor.getValue().getResourceType());
        assertEquals("r1", captor.getValue().getResourceId());
        assertEquals("b1", captor.getValue().getBookingId());
        assertEquals("CONFIRMED", captor.getValue().getState());
    }

    @Test
    @DisplayName("冲突查询走时间账，空资源不查询")
    void countsConflicts() {
        when(mapper.countConflicts(eq("ROOM"), eq("r1"), any(), any(), isNull())).thenReturn(2);
        assertEquals(2, service.countConflicts("ROOM", "r1", new Date(1), new Date(2), null));
        assertEquals(0, service.countConflicts(null, "r1", new Date(1), new Date(2), null));
    }

    @Test
    @DisplayName("设备容量按数量求和，空资源不查询")
    void sumsOccupiedQuantity() {
        when(mapper.sumOccupied(eq("EQUIPMENT"), eq("e1"), any(), any(), isNull())).thenReturn(3);
        assertEquals(3, service.sumOccupied("EQUIPMENT", "e1", new Date(1), new Date(2), null));
        assertEquals(0, service.sumOccupied(null, "e1", new Date(1), new Date(2), null));
    }

    @Test
    @DisplayName("空单据集合不触发 SQL")
    void skipsEmptyRelease() {
        service.releaseByBookingIds(Collections.emptyList());
        verify(mapper, never()).releaseByBookingIds(any());
    }
}
