package org.jeecg.modules.eqkernel.service;

import java.util.Collection;
import java.util.Date;
import java.util.UUID;

import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqkernel.entity.EqReservation;
import org.jeecg.modules.eqkernel.mapper.EqReservationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 时间账入口：把预约单映射为时间轴占位，冲突判断只读这张表。
 */
@Service
public class EqReservationService {

    public static final String RESOURCE_ROOM = "ROOM";
    public static final String RESOURCE_EQUIPMENT = "EQUIPMENT";

    @Autowired
    private EqReservationMapper reservationMapper;

    /** 预约状态变化后同步占位；booking_id 唯一，重复调用不会产生第二条。 */
    public void sync(EqBooking booking, String state) {
        if (booking == null || booking.getId() == null || booking.getRoomId() == null
                || booking.getStartTime() == null || booking.getEndTime() == null) {
            return;
        }
        sync(RESOURCE_ROOM, booking.getRoomId(), booking.getId(),
                booking.getStartTime(), booking.getEndTime(), 1, state);
    }

    public void sync(String resourceType, String resourceId, String businessId,
                     Date start, Date end, int qty, String state) {
        if (resourceType == null || resourceId == null || businessId == null
                || start == null || end == null) {
            return;
        }
        EqReservation reservation = new EqReservation()
                .setId(UUID.randomUUID().toString().replace("-", ""))
                .setResourceType(resourceType)
                .setResourceId(resourceId)
                .setBookingId(businessId)
                .setStartTime(start)
                .setEndTime(end)
                .setQty(Math.max(qty, 1))
                .setState(state)
                .setUpdateTime(new Date());
        reservationMapper.upsert(reservation);
    }

    public int countConflicts(String resourceType, String resourceId, Date start, Date end, String excludeBookingId) {
        if (resourceType == null || resourceId == null || start == null || end == null) {
            return 0;
        }
        return reservationMapper.countConflicts(resourceType, resourceId, start, end, excludeBookingId);
    }

    /** 设备容量口径：重叠时段内仍占位的数量之和，而不是单据条数。 */
    public int sumOccupied(String resourceType, String resourceId, Date start, Date end, String excludeBookingId) {
        if (resourceType == null || resourceId == null || start == null || end == null) {
            return 0;
        }
        return reservationMapper.sumOccupied(resourceType, resourceId, start, end, excludeBookingId);
    }

    public void releaseByBookingIds(Collection<String> bookingIds) {
        if (bookingIds == null || bookingIds.isEmpty()) {
            return;
        }
        reservationMapper.releaseByBookingIds(bookingIds);
    }

    public void releaseByBookingId(String bookingId) {
        if (bookingId == null || bookingId.isEmpty()) {
            return;
        }
        releaseByBookingIds(java.util.Collections.singletonList(bookingId));
    }
}
