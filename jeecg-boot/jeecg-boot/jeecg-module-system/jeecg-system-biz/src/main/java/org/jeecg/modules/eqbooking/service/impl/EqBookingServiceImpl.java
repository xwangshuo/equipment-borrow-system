package org.jeecg.modules.eqbooking.service.impl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqbooking.mapper.EqBookingMapper;
import org.jeecg.modules.eqbooking.service.IEqBookingService;
import org.jeecg.modules.eqcommon.constant.EqBookingStatus;
import org.jeecg.modules.eqcommon.rule.EqBizRules;
import org.jeecg.modules.eqkernel.entity.EqReservation;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqOutboxService;
import org.jeecg.modules.eqkernel.service.EqReservationService;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.jeecg.modules.eqroom.mapper.EqRoomMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 场地预约业务实现
 * 状态：0待审核 1已通过 2已驳回 3使用中 4已完成 5已取消 6已爽约
 *
 * 冲突口径：同一场地，eq_reservation 中 HELD/CONFIRMED/ACTIVE 的时段相交即冲突。
 * 提交时对场地行加锁，保证同一场地的并发提交串行化；冲突判断读时间账而不是业务单状态。
 *
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Slf4j
@Service
public class EqBookingServiceImpl extends ServiceImpl<EqBookingMapper, EqBooking> implements IEqBookingService {

    private static final String PENDING = EqBookingStatus.PENDING;
    private static final String APPROVED = EqBookingStatus.APPROVED;
    private static final String REJECTED = EqBookingStatus.REJECTED;
    private static final String IN_USE = EqBookingStatus.IN_USE;
    private static final String FINISHED = EqBookingStatus.FINISHED;
    private static final String CANCELED = EqBookingStatus.CANCELED;
    private static final String NO_SHOW = EqBookingStatus.NO_SHOW;

    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final int MAX_HOURS = 12;
    private static final int CHECKIN_EARLY_MINUTES = 120;

    @Autowired
    private EqBookingMapper bookingMapper;
    @Autowired
    private EqRoomMapper roomMapper;
    @Autowired
    private EqNoticeMapper noticeMapper;
    @Autowired
    private EqStateLogService stateLogService;
    @Autowired
    private EqAuditLogService auditLogService;
    @Autowired
    private EqReservationService reservationService;
    @Autowired
    private EqOutboxService outboxService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqBooking submit(EqBooking booking, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (booking == null || booking.getRoomId() == null || booking.getRoomId().isEmpty()) {
            throw new JeecgBootException("请选择场地");
        }
        Date start = booking.getStartTime();
        Date end = booking.getEndTime();
        if (start == null || end == null) {
            throw new JeecgBootException("请选择预约开始与结束时间");
        }
        if (!end.after(start)) {
            throw new JeecgBootException("结束时间必须晚于开始时间");
        }
        LocalDate startDate = toLocalDate(start);
        LocalDate endDate = toLocalDate(end);
        if (!startDate.equals(endDate)) {
            throw new JeecgBootException("场地预约不支持跨天，请拆分为两条预约");
        }
        // 用毫秒精确判断而不是 toHours()：toHours 会截断零头，12 小时 30 分会被当成 12 小时放过
        if (!EqBizRules.withinHours(start, end, MAX_HOURS)) {
            throw new JeecgBootException("单次预约不得超过 " + MAX_HOURS + " 小时");
        }
        if (start.getTime() < System.currentTimeMillis() - 5L * 60 * 1000) {
            throw new JeecgBootException("不能预约已经过去的时间");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new JeecgBootException("不能预约已经过去的日期");
        }

        // 场地行锁：同一场地的并发提交串行化，锁住后再做冲突检测
        String locked = bookingMapper.lockRoom(booking.getRoomId());
        if (locked == null) {
            throw new JeecgBootException("场地不存在或已删除");
        }
        EqRoom room = roomMapper.selectById(booking.getRoomId());
        if (room == null || !"1".equals(room.getStatus())) {
            throw new JeecgBootException("场地当前不可预约（停用或维护中）");
        }
        LocalTime openStart = parseTime(room.getOpenStart(), LocalTime.of(8, 0));
        LocalTime openEnd = parseTime(room.getOpenEnd(), LocalTime.of(22, 0));
        LocalTime bookingStart = toLocalTime(start);
        LocalTime bookingEnd = toLocalTime(end);
        if (bookingStart.isBefore(openStart) || bookingEnd.isAfter(openEnd)) {
            throw new JeecgBootException("预约时段超出场地开放时间 " + room.getOpenStart() + " - " + room.getOpenEnd());
        }
        int people = booking.getNumPeople() == null ? 1 : booking.getNumPeople();
        if (people <= 0) {
            throw new JeecgBootException("使用人数必须大于 0");
        }
        if (room.getCapacity() != null && room.getCapacity() > 0 && people > room.getCapacity()) {
            throw new JeecgBootException("使用人数超过场地容量（最多 " + room.getCapacity() + " 人）");
        }
        int conflict = reservationService.countConflicts(
                EqReservationService.RESOURCE_ROOM, booking.getRoomId(), start, end, null);
        if (conflict > 0) {
            throw new JeecgBootException("该时段与已有预约冲突，请选择其他时段");
        }

        booking.setId(null);
        booking.setBookingNo(nextNo(booking));
        booking.setRoomName(room.getRoomName());
        booking.setApplicantId(user.getId());
        booking.setApplicantName(user.getRealname());
        booking.setNumPeople(people);
        booking.setBookingDate(Date.from(startDate.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        booking.setStatus(PENDING);
        booking.setApprover(null);
        booking.setApproveTime(null);
        booking.setApproveRemark(null);
        booking.setCheckinTime(null);
        booking.setActualEndTime(null);
        booking.setCreateBy(user.getUsername());
        booking.setCreateTime(new Date());
        booking.setUpdateBy(null);
        booking.setUpdateTime(null);
        booking.setSysOrgCode(user.getOrgCode());
        booking.setDelFlag(0);
        this.save(booking);
        reservationService.sync(booking, EqReservation.HELD);
        return booking;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(String id, boolean pass, String remark, LoginUser user) {
        requireUser(user);
        EqBooking db = requireBooking(id);
        if (!PENDING.equals(db.getStatus())) {
            throw new JeecgBootException("只有待审核的预约可以审核");
        }
        if (remark != null && remark.length() > 1000) {
            throw new JeecgBootException("审核意见不能超过 1000 字");
        }
        String oldStatus = db.getStatus();
        String toState = pass ? APPROVED : REJECTED;
        String traceId = newTraceId();
        Date now = new Date();
        EqBooking patch = new EqBooking()
                .setStatus(toState)
                .setApprover(user.getRealname())
                .setApproveTime(now)
                .setApproveRemark(remark == null ? "" : remark)
                .setUpdateBy(user.getUsername())
                .setUpdateTime(now);
        boolean updated = this.update(patch, new QueryWrapper<EqBooking>()
                .eq("id", id).eq("status", PENDING));
        if (!updated) {
            throw stateChanged();
        }
        stateLogService.record("BOOKING", id, oldStatus, "APPROVE", toState, user, traceId);
        auditLogService.record(user, "BOOKING_APPROVE", "BOOKING", id,
                bookingSnapshot(db, oldStatus), bookingSnapshot(db, toState), traceId);
        reservationService.sync(db, pass ? EqReservation.CONFIRMED : EqReservation.RELEASED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkin(String id, LoginUser user, boolean canManageAll) {
        requireUser(user);
        EqBooking db = requireBooking(id);
        if (!APPROVED.equals(db.getStatus())) {
            throw new JeecgBootException("只有已通过的预约可以签到");
        }
        if (!canManageAll && !isOwner(db, user)) {
            throw new JeecgBootException("只能为本人预约签到");
        }
        Date now = new Date();
        Date early = new Date(db.getStartTime().getTime() - CHECKIN_EARLY_MINUTES * 60L * 1000);
        if (now.before(early)) {
            throw new JeecgBootException("开始前 " + CHECKIN_EARLY_MINUTES + " 分钟才可以签到");
        }
        if (now.after(db.getEndTime())) {
            throw new JeecgBootException("预约时段已结束，无法签到");
        }
        String traceId = newTraceId();
        EqBooking patch = new EqBooking()
                .setStatus(IN_USE)
                .setCheckinTime(now)
                .setUpdateBy(user.getUsername())
                .setUpdateTime(now);
        boolean updated = this.update(patch, new QueryWrapper<EqBooking>()
                .eq("id", id).eq("status", APPROVED));
        if (!updated) {
            throw stateChanged();
        }
        stateLogService.record("BOOKING", id, APPROVED, "CHECKIN", IN_USE, user, traceId);
        auditLogService.record(user, "BOOKING_CHECKIN", "BOOKING", id,
                bookingSnapshot(db, APPROVED), bookingSnapshot(db, IN_USE), traceId);
        reservationService.sync(db, EqReservation.ACTIVE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(String id, LoginUser user, boolean canManageAll) {
        requireUser(user);
        EqBooking db = requireBooking(id);
        if (!IN_USE.equals(db.getStatus())) {
            throw new JeecgBootException("只有使用中的预约可以结束");
        }
        if (!canManageAll && !isOwner(db, user)) {
            throw new JeecgBootException("只能结束本人的预约");
        }
        Date now = new Date();
        String traceId = newTraceId();
        EqBooking patch = new EqBooking()
                .setStatus(FINISHED)
                .setActualEndTime(now)
                .setUpdateBy(user.getUsername())
                .setUpdateTime(now);
        boolean updated = this.update(patch, new QueryWrapper<EqBooking>()
                .eq("id", id).eq("status", IN_USE));
        if (!updated) {
            throw stateChanged();
        }
        stateLogService.record("BOOKING", id, IN_USE, "FINISH", FINISHED, user, traceId);
        auditLogService.record(user, "BOOKING_FINISH", "BOOKING", id,
                bookingSnapshot(db, IN_USE), bookingSnapshot(db, FINISHED), traceId);
        reservationService.sync(db, EqReservation.RELEASED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(String id, LoginUser user, boolean canManageAll) {
        requireUser(user);
        EqBooking db = requireBooking(id);
        if (IN_USE.equals(db.getStatus()) || FINISHED.equals(db.getStatus())) {
            throw new JeecgBootException("预约已在使用或已完成，不能取消");
        }
        if (CANCELED.equals(db.getStatus()) || REJECTED.equals(db.getStatus()) || NO_SHOW.equals(db.getStatus())) {
            throw new JeecgBootException("预约已结束，无需取消");
        }
        if (!canManageAll && !isOwner(db, user)) {
            throw new JeecgBootException("只能取消本人的预约");
        }
        String oldStatus = db.getStatus();
        Date now = new Date();
        String traceId = newTraceId();
        EqBooking patch = new EqBooking()
                .setStatus(CANCELED)
                .setUpdateBy(user.getUsername())
                .setUpdateTime(now);
        boolean updated = this.update(patch, new QueryWrapper<EqBooking>()
                .eq("id", id).eq("status", oldStatus));
        if (!updated) {
            throw stateChanged();
        }
        stateLogService.record("BOOKING", id, oldStatus, "CANCEL", CANCELED, user, traceId);
        auditLogService.record(user, "BOOKING_CANCEL", "BOOKING", id,
                bookingSnapshot(db, oldStatus), bookingSnapshot(db, CANCELED), traceId);
        reservationService.sync(db, EqReservation.RELEASED);
    }

    @Override
    public Map<String, Integer> statusCount(String createBy, String applicantId) {
        Map<String, Integer> result = new HashMap<>();
        result.put(PENDING, 0);
        result.put(APPROVED, 0);
        result.put(REJECTED, 0);
        result.put(IN_USE, 0);
        result.put(FINISHED, 0);
        result.put(CANCELED, 0);
        result.put(NO_SHOW, 0);
        QueryWrapper<EqBooking> wrapper = new QueryWrapper<>();
        wrapper.select("status", "COUNT(*) AS cnt");
        if (createBy != null && !createBy.isEmpty()) {
            wrapper.and(w -> w.eq("create_by", createBy).or().eq("applicant_id", applicantId));
        }
        wrapper.groupBy("status");
        for (Map<String, Object> row : this.listMaps(wrapper)) {
            String status = String.valueOf(row.get("status"));
            Object cnt = row.get("cnt");
            result.put(status, cnt == null ? 0 : Integer.parseInt(String.valueOf(cnt)));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markNoShow() {
        Date now = new Date();
        List<EqBooking> noShows = this.list(new QueryWrapper<EqBooking>()
                .eq("status", APPROVED)
                .isNull("checkin_time")
                .lt("end_time", now));
        if (noShows.isEmpty()) {
            return 0;
        }
        int marked = bookingMapper.markNoShow();
        reservationService.releaseByBookingIds(noShows.stream().map(EqBooking::getId).collect(java.util.stream.Collectors.toList()));
        String traceId = newTraceId();
        for (EqBooking booking : noShows) {
            stateLogService.record("BOOKING", booking.getId(), APPROVED, "NO_SHOW", NO_SHOW, null, traceId);
            auditLogService.record(null, "BOOKING_NO_SHOW", "BOOKING", booking.getId(),
                    bookingSnapshot(booking, APPROVED), bookingSnapshot(booking, NO_SHOW), traceId);
            if (booking.getApplicantId() == null || booking.getApplicantId().isEmpty()) {
                continue;
            }
            outboxService.publishNotice(booking.getId(), booking.getApplicantId(), "场地预约爽约提醒",
                    "您预约的【" + booking.getRoomName() + "】于 "
                            + formatMinute(booking.getStartTime()) + " 开始，因未签到已记为爽约。"
                            + "累计爽约会影响后续预约，请按时到场或提前取消。",
                    booking.getSysOrgCode());
        }
        return marked;
    }

    @Override
    public long countActiveByRoom(String roomId) {
        QueryWrapper<EqBooking> wrapper = new QueryWrapper<>();
        wrapper.eq("room_id", roomId).in("status", PENDING, APPROVED, IN_USE);
        return this.count(wrapper);
    }

    private EqBooking requireBooking(String id) {
        EqBooking db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("预约不存在或已删除");
        }
        return db;
    }

    private void requireUser(LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
    }

    private boolean isOwner(EqBooking booking, LoginUser user) {
        if (booking.getApplicantId() != null) {
            return booking.getApplicantId().equals(user.getId());
        }
        return booking.getCreateBy() != null && booking.getCreateBy().equals(user.getUsername());
    }

    private JeecgBootException stateChanged() {
        return new JeecgBootException("预约状态已变更，请刷新后重试");
    }

    private String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private Map<String, Object> bookingSnapshot(EqBooking booking, String status) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", booking.getId());
        snapshot.put("status", status);
        snapshot.put("roomId", booking.getRoomId());
        snapshot.put("applicantId", booking.getApplicantId());
        snapshot.put("startTime", booking.getStartTime());
        snapshot.put("endTime", booking.getEndTime());
        snapshot.put("approver", booking.getApprover());
        snapshot.put("approveRemark", booking.getApproveRemark());
        return snapshot;
    }

    /** YY + 时间戳 + 3 位随机，唯一键冲突时重试 */
    private String nextNo(EqBooking booking) {
        for (int i = 0; i < 3; i++) {
            String no = "YY" + java.time.LocalDateTime.now().format(NO_TIME)
                    + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (this.count(new QueryWrapper<EqBooking>().eq("booking_no", no)) == 0) {
                return no;
            }
        }
        throw new JeecgBootException("预约单号生成冲突，请稍后重试");
    }

    private static LocalDate toLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String formatMinute(Date date) {
        if (date == null) {
            return "—";
        }
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                .format(date.toInstant().atZone(ZoneId.systemDefault()));
    }

    private static LocalTime toLocalTime(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
    }

    private static LocalTime parseTime(String value, LocalTime fallback) {
        try {
            return LocalTime.parse(value);
        } catch (Exception e) {
            return fallback;
        }
    }
}
