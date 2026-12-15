package org.jeecg.modules.eqapply.service.impl;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.entity.EqApply;
import org.jeecg.modules.eqapply.entity.EqRoleRule;
import org.jeecg.modules.eqcommon.constant.EqApplyStatus;
import org.jeecg.modules.eqcommon.rule.EqBizRules;
import org.jeecg.modules.eqapply.mapper.EqApplyMapper;
import org.jeecg.modules.eqapply.mapper.EqRoleRuleMapper;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.mapper.EqEquipmentMapper;
import org.jeecg.modules.eqkernel.service.EqApplyApprovalService;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqOutboxService;
import org.jeecg.modules.eqkernel.service.EqReservationService;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.jeecg.modules.eqnotice.entity.EqNotice;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.jeecg.modules.eqrecord.entity.EqRecord;
import org.jeecg.modules.eqrecord.mapper.EqRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 设备借用申请业务实现
 * 状态：0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期 6待二级审批 7已取消
 *
 * 库存口径（V3.0）：
 * 1. 能否借用按“设备总数 - 该时段已占用台数”判断，占用状态为 1/3/5/6；
 * 2. available_num 表示“当前在库可发放台数”，只在借出时扣减、归还时回补，审批不扣库存；
 * 3. 同一设备的审批用设备行锁串行化，状态流转用 CAS，避免并发重复审批。
 *
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V3.0
 */
@Slf4j
@Service
public class EqApplyServiceImpl extends ServiceImpl<EqApplyMapper, EqApply> implements IEqApplyService {

    private static final String PENDING = EqApplyStatus.PENDING;
    private static final String APPROVED = EqApplyStatus.APPROVED;
    private static final String REJECTED = EqApplyStatus.REJECTED;
    private static final String LENT = EqApplyStatus.LENT;
    private static final String RETURNED = EqApplyStatus.RETURNED;
    private static final String OVERDUE = EqApplyStatus.OVERDUE;
    private static final String SECOND = EqApplyStatus.SECOND;
    private static final String CANCELED = EqApplyStatus.CANCELED;

    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long START_TOLERANCE_MS = 2L * 60 * 1000;
    private static final int DEFAULT_MAX_DAYS = 3;
    private static final int MAX_HARD_LIMIT = 30;
    private static final int MAX_PURPOSE_LENGTH = 500;
    private static final int MAX_REMARK_LENGTH = 500;
    private static final int MAX_REMARK_TOTAL_LENGTH = 1000;

    private static final DateTimeFormatter APPLY_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter MINUTE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    /** 到期提醒通知标题，查重时按该标题过滤 */
    private static final String DUE_REMIND_TITLE = "设备借用到期提醒";

    @Autowired
    private EqApplyMapper applyMapper;
    @Autowired
    private EqEquipmentMapper equipmentMapper;
    @Autowired
    private EqRecordMapper recordMapper;
    @Autowired
    private EqNoticeMapper noticeMapper;
    @Autowired
    private EqRoleRuleMapper roleRuleMapper;
    @Autowired
    private EqStateLogService stateLogService;
    @Autowired
    private EqAuditLogService auditLogService;
    @Autowired
    private EqStockLedgerService stockLedgerService;
    @Autowired
    private EqApplyApprovalService approvalService;
    @Autowired
    private EqReservationService reservationService;
    @Autowired
    private EqOutboxService outboxService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqApply submit(EqApply apply, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        Date now = new Date();
        String traceId = newTraceId();
        EqEquipment equipment = validateApply(apply, null, user.getId(), now, true);
        fillNewApply(apply, equipment, user, now);

        for (int attempt = 0; ; attempt++) {
            apply.setApplyNo(nextApplyNo());
            try {
                this.save(apply);
                stateLogService.record("APPLY", apply.getId(), "", "SUBMIT", PENDING, user, traceId);
                auditLogService.record(user, "APPLY_SUBMIT", "APPLY", apply.getId(),
                        null, applySnapshot(apply, PENDING), traceId);
                return apply;
            } catch (DuplicateKeyException e) {
                if (attempt >= 2) {
                    throw new JeecgBootException("申请单号生成冲突，请稍后重试");
                }
                log.warn("[设备借用] 申请单号冲突，重新生成，applyNo={}", apply.getApplyNo());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void prepareImport(List<EqApply> list, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (list == null || list.isEmpty()) {
            return;
        }
        Date now = new Date();
        int row = 0;
        Set<String> usedApplyNo = new HashSet<>();
        for (EqApply apply : list) {
            row++;
            try {
                EqEquipment equipment = validateApply(apply, null, user.getId(), now, true);
                fillNewApply(apply, equipment, user, now);
                // 同一批内单号去重，避免 saveBatch 撞唯一键导致整批回滚
                String applyNo = nextApplyNo();
                for (int i = 0; i < 20 && !usedApplyNo.add(applyNo); i++) {
                    applyNo = nextApplyNo();
                }
                apply.setApplyNo(applyNo);
            } catch (JeecgBootException e) {
                // 整批导入按失败处理，避免把不合规申请静默塞进待审批队列
                throw new JeecgBootException("第 " + row + " 行导入失败：" + e.getMessage());
            }
        }
    }

    /**
     * 新增（提交/导入）时由服务端统一写入的字段：
     * 状态、申请人、审批人、单号、审计信息一律不接受外部传值。
     */
    private void fillNewApply(EqApply apply, EqEquipment equipment, LoginUser user, Date now) {
        apply.setId(null);
        apply.setApplicantId(user.getId());
        apply.setApplicantName(user.getRealname());
        apply.setEquipmentName(equipment.getEquipmentName());
        apply.setNum(apply.getNum() == null ? 1 : apply.getNum());
        apply.setStatus(PENDING);
        apply.setApprover(null);
        apply.setApproveTime(null);
        apply.setApproveRemark(null);
        apply.setFirstApprover(null);
        apply.setFirstApproverId(null);
        apply.setFirstApproveTime(null);
        apply.setCreateBy(user.getUsername());
        apply.setCreateTime(now);
        apply.setUpdateBy(null);
        apply.setUpdateTime(null);
        apply.setSysOrgCode(user.getOrgCode());
        apply.setDelFlag(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqApply edit(EqApply apply, LoginUser user, boolean canManageAll) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (apply == null || apply.getId() == null || apply.getId().isEmpty()) {
            throw new JeecgBootException("缺少申请ID");
        }
        EqApply db = this.getById(apply.getId());
        if (db == null) {
            throw new JeecgBootException("申请单不存在");
        }
        if (!PENDING.equals(db.getStatus()) && !SECOND.equals(db.getStatus())) {
            throw new JeecgBootException("只有待审批或待二级审批的申请可以编辑");
        }
        boolean owner = isOwner(db, user);
        if (!owner && !canManageAll) {
            throw new JeecgBootException("只能编辑本人的申请");
        }

        if (apply.getEquipmentId() == null) {
            apply.setEquipmentId(db.getEquipmentId());
        }
        if (apply.getNum() == null) {
            apply.setNum(db.getNum());
        }
        if (apply.getStartTime() == null) {
            apply.setStartTime(db.getStartTime());
        }
        if (apply.getEndTime() == null) {
            apply.setEndTime(db.getEndTime());
        }
        if (apply.getPurpose() == null) {
            apply.setPurpose(db.getPurpose());
        }
        // 局部编辑未传担保字段时沿用原值，避免校外人员改用途把担保信息清空
        if (apply.getGuarantorName() == null) {
            apply.setGuarantorName(db.getGuarantorName());
        }
        if (apply.getGuarantorPhone() == null) {
            apply.setGuarantorPhone(db.getGuarantorPhone());
        }
        if (apply.getGuarantorDept() == null) {
            apply.setGuarantorDept(db.getGuarantorDept());
        }

        boolean timeChanged = !Objects.equals(db.getStartTime(), apply.getStartTime())
                || !Objects.equals(db.getEndTime(), apply.getEndTime());
        boolean keyChanged = !Objects.equals(db.getEquipmentId(), apply.getEquipmentId())
                || !Objects.equals(db.getNum(), apply.getNum())
                || timeChanged;
        if (SECOND.equals(db.getStatus()) && keyChanged) {
            throw new JeecgBootException("该申请已进入二级审批，只能修改用途说明");
        }

        String applicantId = db.getApplicantId() == null ? user.getId() : db.getApplicantId();
        EqEquipment equipment = validateApply(apply, db.getId(), applicantId, new Date(), timeChanged);
        apply.setEquipmentName(equipment.getEquipmentName());
        // 状态不由编辑接口写：用当前状态做 CAS，避免与审批并发时把已通过/已驳回的单据改回待审批
        String oldStatus = db.getStatus();
        String traceId = newTraceId();
        apply.setStatus(null);
        apply.setApplyNo(db.getApplyNo());
        apply.setApplicantId(db.getApplicantId());
        apply.setApplicantName(db.getApplicantName());
        apply.setApprover(db.getApprover());
        apply.setApproveTime(db.getApproveTime());
        apply.setApproveRemark(db.getApproveRemark());
        apply.setFirstApprover(db.getFirstApprover());
        apply.setFirstApproverId(db.getFirstApproverId());
        apply.setFirstApproveTime(db.getFirstApproveTime());
        apply.setCreateBy(db.getCreateBy());
        apply.setCreateTime(db.getCreateTime());
        apply.setSysOrgCode(db.getSysOrgCode());
        apply.setDelFlag(db.getDelFlag());
        apply.setUpdateBy(user.getUsername());
        apply.setUpdateTime(new Date());
        boolean updated = this.update(apply, new QueryWrapper<EqApply>()
                .eq("id", db.getId()).eq("status", oldStatus));
        if (!updated) {
            throw stateChanged();
        }
        apply.setStatus(oldStatus);
        auditLogService.record(user, "APPLY_EDIT", "APPLY", db.getId(),
                applySnapshot(db, oldStatus), applySnapshot(apply, oldStatus), traceId);
        return apply;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(String id, boolean pass, String remark, LoginUser user, boolean second, boolean special) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        EqApply apply = this.getById(id);
        if (apply == null) {
            throw new JeecgBootException("申请单不存在");
        }
        String expected = second ? SECOND : PENDING;
        if (!expected.equals(apply.getStatus())) {
            throw new JeecgBootException(second ? "该单不在待二级审批状态" : "该单不在待审批状态");
        }
        if (isOwner(apply, user)) {
            throw new JeecgBootException("不能审批本人提交的申请");
        }
        if (second && isSameAsFirstApprover(apply, user)) {
            throw new JeecgBootException("一级审批人与二级审批人不能为同一人");
        }

        String safeRemark = truncate(remark, MAX_REMARK_LENGTH);
        Date now = new Date();
        String traceId = newTraceId();
        String oldStatus = apply.getStatus();
        if (!pass) {
            int rows = second
                    ? applyMapper.reviewNext(id, SECOND, REJECTED, user.getRealname(), now, safeRemark, user.getUsername())
                    : applyMapper.reviewFirst(id, PENDING, REJECTED, user.getRealname(), user.getId(), now, safeRemark, user.getUsername());
            if (rows == 0) {
                throw stateChanged();
            }
            approvalService.record(id, special ? 3 : (second ? 2 : 1), user, "REJECT", safeRemark);
            stateLogService.record("APPLY", id, oldStatus, "REJECT", REJECTED, user, traceId);
            auditLogService.record(user, "APPLY_REJECT", "APPLY", id,
                    applySnapshot(apply, oldStatus), applySnapshot(apply, REJECTED), traceId);
            reservationService.releaseByBookingId(id);
            return;
        }

        // 锁住设备行，串行化同一设备的审批；同时复核设备状态与时段容量
        if (equipmentMapper.lockById(apply.getEquipmentId()) == null) {
            throw new JeecgBootException("设备不存在或已删除，无法审批");
        }
        EqEquipment equipment = equipmentMapper.selectById(apply.getEquipmentId());
        if (equipment == null || !"1".equals(equipment.getStatus())) {
            throw new JeecgBootException(deviceUnavailableMessage(equipment, "无法审批通过"));
        }
        int num = apply.getNum() == null ? 1 : apply.getNum();
        int total = equipment.getTotalNum() == null ? 1 : equipment.getTotalNum();
        int occupied = nvl(reservationService.sumOccupied(
                EqReservationService.RESOURCE_EQUIPMENT, apply.getEquipmentId(),
                apply.getStartTime(), apply.getEndTime(), apply.getId()));
        if (occupied + num > total) {
            throw new JeecgBootException("该设备在借用时段已被占用，无法审批通过");
        }

        long days = daysBetween(apply.getStartTime(), apply.getEndTime());
        boolean needSecond = !second && (days >= 7 || num >= 5 || needDeptApproval(apply.getApplicantId()));

        int rows;
        String toState = second ? APPROVED : (needSecond ? SECOND : APPROVED);
        if (second) {
            rows = applyMapper.reviewNext(id, SECOND, APPROVED, user.getRealname(), now, safeRemark, user.getUsername());
        } else {
            rows = applyMapper.reviewFirst(id, PENDING, toState,
                    user.getRealname(), user.getId(), now, safeRemark, user.getUsername());
        }
        if (rows == 0) {
            throw stateChanged();
        }
        // 特批单独打标：普通审批/驳回保持默认 0，列表、详情、导出据此展示“特批”
        if (special) {
            this.lambdaUpdate()
                    .set(EqApply::getApproveType, "1")
                    .eq(EqApply::getId, id)
                    .update();
        }
        approvalService.record(id, special ? 3 : (second ? 2 : 1), user, "APPROVE", safeRemark);
        stateLogService.record("APPLY", id, oldStatus, second ? "APPROVE_SECOND" : "APPROVE", toState, user, traceId);
        auditLogService.record(user, special ? "APPLY_APPROVE_SPECIAL" : "APPLY_APPROVE", "APPLY", id,
                applySnapshot(apply, oldStatus), applySnapshot(apply, toState), traceId);
        reservationService.sync(EqReservationService.RESOURCE_EQUIPMENT, apply.getEquipmentId(), id,
                apply.getStartTime(), apply.getEndTime(), num, org.jeecg.modules.eqkernel.entity.EqReservation.CONFIRMED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void lend(String id, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        EqApply apply = this.getById(id);
        if (apply == null) {
            throw new JeecgBootException("申请单不存在");
        }
        String traceId = newTraceId();
        if (!APPROVED.equals(apply.getStatus())) {
            throw new JeecgBootException("只有已通过的申请才能登记借出");
        }
        if (equipmentMapper.lockById(apply.getEquipmentId()) == null) {
            throw new JeecgBootException("设备不存在或已删除，无法登记借出");
        }
        EqEquipment equipment = equipmentMapper.selectById(apply.getEquipmentId());
        if (equipment == null || !"1".equals(equipment.getStatus())) {
            throw new JeecgBootException(deviceUnavailableMessage(equipment, "无法登记借出"));
        }
        int rows = applyMapper.casStatus(id, APPROVED, LENT, user.getUsername());
        if (rows == 0) {
            throw stateChanged();
        }
        int num = apply.getNum() == null ? 1 : apply.getNum();
        if (equipmentMapper.deductStock(apply.getEquipmentId(), num) == 0) {
            throw new JeecgBootException("设备在库数量不足，无法借出");
        }

        Date now = new Date();
        EqRecord record = new EqRecord();
        record.setApplyId(apply.getId());
        record.setEquipmentId(apply.getEquipmentId());
        record.setBorrowTime(now);
        record.setIsOverdue("0");
        record.setOperator(user.getRealname());
        record.setCreateBy(user.getUsername());
        record.setCreateTime(now);
        record.setSysOrgCode(user.getOrgCode());
        record.setDelFlag(0);
        recordMapper.insert(record);

        stateLogService.record("APPLY", id, APPROVED, "LEND", LENT, user, traceId);
        stockLedgerService.recordChange(apply.getEquipmentId(), "BORROW_OUT", "APPLY", id, user, equipment, traceId);
        auditLogService.record(user, "APPLY_LEND", "APPLY", id,
                applySnapshot(apply, APPROVED), applySnapshot(apply, LENT), traceId);
        reservationService.sync(EqReservationService.RESOURCE_EQUIPMENT, apply.getEquipmentId(), id,
                apply.getStartTime(), apply.getEndTime(), num, org.jeecg.modules.eqkernel.entity.EqReservation.ACTIVE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBack(String id, String damageDesc, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        EqApply apply = this.getById(id);
        if (apply == null) {
            throw new JeecgBootException("申请单不存在");
        }
        String traceId = newTraceId();
        String oldStatus = apply.getStatus();
        if (!LENT.equals(apply.getStatus()) && !OVERDUE.equals(apply.getStatus())) {
            throw new JeecgBootException("只有已借出或已超期的申请才能登记归还");
        }
        Date now = new Date();
        // 先锁设备行，再 CAS 申请状态：报废/盘点也先锁设备行，保证“归还回补”和“数量重算”串行
        if (equipmentMapper.lockById(apply.getEquipmentId()) == null) {
            throw new JeecgBootException("归还失败：设备记录已不存在，请联系设备管理员核对库存后重试");
        }
        EqEquipment equipmentBefore = equipmentMapper.selectById(apply.getEquipmentId());
        // 先 CAS 改状态，重复提交只有一个请求能成功，避免库存回补两次
        int rows = applyMapper.casStatus(id, apply.getStatus(), RETURNED, user.getUsername());
        if (rows == 0) {
            throw stateChanged();
        }

        boolean overdue = apply.getEndTime() != null && apply.getEndTime().before(now);
        EqRecord record = recordMapper.selectList(new QueryWrapper<EqRecord>()
                        .eq("apply_id", apply.getId())
                        .orderByDesc("create_time"))
                .stream().findFirst().orElse(null);
        if (record != null) {
            record.setReturnTime(now);
            record.setIsOverdue(overdue ? "1" : "0");
            if (damageDesc != null && !damageDesc.isEmpty()) {
                record.setDamageDesc(damageDesc);
            }
            record.setUpdateBy(user.getUsername());
            record.setUpdateTime(now);
            recordMapper.updateById(record);
        } else {
            log.warn("[设备借用] 归还时未找到借还流水 applyId={}", id);
        }

        int num = apply.getNum() == null ? 1 : apply.getNum();
        int restored = equipmentMapper.restoreStock(apply.getEquipmentId(), num);
        if (restored == 0 && equipmentMapper.selectById(apply.getEquipmentId()) == null) {
            // 设备行已不存在：必须回滚，否则单据已是“已归还”而库存永久少一台
            throw new JeecgBootException("归还失败：设备记录已不存在，请联系设备管理员核对库存后重试");
        }
        stateLogService.record("APPLY", id, oldStatus, "RETURN", RETURNED, user, traceId);
        stockLedgerService.recordChange(apply.getEquipmentId(), "RETURN", "APPLY", id, user, equipmentBefore, traceId);
        auditLogService.record(user, "APPLY_RETURN", "APPLY", id,
                applySnapshot(apply, oldStatus), applySnapshot(apply, RETURNED), traceId);
        reservationService.releaseByBookingId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(String id, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        EqApply apply = this.getById(id);
        if (apply == null) {
            throw new JeecgBootException("申请单不存在");
        }
        if (!isOwner(apply, user)) {
            throw new JeecgBootException("只能取消本人提交的申请");
        }
        if (!PENDING.equals(apply.getStatus()) && !SECOND.equals(apply.getStatus()) && !APPROVED.equals(apply.getStatus())) {
            throw new JeecgBootException("只有待审批、待二级审批或已通过的申请可以取消");
        }
        String oldStatus = apply.getStatus();
        String traceId = newTraceId();
        int rows = applyMapper.casStatus(id, oldStatus, CANCELED, user.getUsername());
        if (rows == 0) {
            throw stateChanged();
        }
        stateLogService.record("APPLY", id, oldStatus, "CANCEL", CANCELED, user, traceId);
        auditLogService.record(user, "APPLY_CANCEL", "APPLY", id,
                applySnapshot(apply, oldStatus), applySnapshot(apply, CANCELED), traceId);
        reservationService.releaseByBookingId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renew(String id, Date newEndTime, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        EqApply apply = this.getById(id);
        if (apply == null) {
            throw new JeecgBootException("申请单不存在");
        }
        if (!isOwner(apply, user)) {
            throw new JeecgBootException("只能续借本人提交的申请");
        }
        if (!APPROVED.equals(apply.getStatus()) && !LENT.equals(apply.getStatus())) {
            throw new JeecgBootException("只有已通过或已借出的申请可以续借");
        }
        String oldStatus = apply.getStatus();
        Date oldEndTime = apply.getEndTime();
        String traceId = newTraceId();
        if (newEndTime == null || !newEndTime.after(apply.getEndTime())) {
            throw new JeecgBootException("续借后的结束时间必须晚于原结束时间");
        }
        // 角色规则二次校验：临时借用人等角色不允许续借，不能只靠按钮权限位拦截
        if (!renewAllowed(apply.getApplicantId())) {
            throw new JeecgBootException("当前借用角色不允许续借，请按期归还后重新提交申请");
        }
        long totalDays = daysBetween(apply.getStartTime(), newEndTime);
        int maxDays = maxDaysFor(apply.getApplicantId());
        if (totalDays > maxDays) {
            throw new JeecgBootException("续借后总时长将超过当前角色的 " + maxDays + " 天上限");
        }
        if (equipmentMapper.lockById(apply.getEquipmentId()) == null) {
            throw new JeecgBootException("设备不存在或已删除，无法续借");
        }
        EqEquipment equipment = equipmentMapper.selectById(apply.getEquipmentId());
        if (equipment == null || !"1".equals(equipment.getStatus())) {
            throw new JeecgBootException(deviceUnavailableMessage(equipment, "无法续借"));
        }
        int num = apply.getNum() == null ? 1 : apply.getNum();
        int total = equipment.getTotalNum() == null ? 1 : equipment.getTotalNum();
        // 只检查新增的 [原结束时间, 新结束时间] 区间，原时段已被本单独占
        int occupied = nvl(reservationService.sumOccupied(
                EqReservationService.RESOURCE_EQUIPMENT, apply.getEquipmentId(),
                apply.getEndTime(), newEndTime, apply.getId()));
        if (occupied + num > total) {
            throw new JeecgBootException("原时段之后已有其他借用，无法续借");
        }
        apply.setEndTime(newEndTime);
        apply.setUpdateBy(user.getUsername());
        apply.setUpdateTime(new Date());
        // 带状态条件的更新：并发取消/归还/第二笔续借只有一个能生效
        if (applyMapper.renewEndTime(id, apply.getStatus(), newEndTime, user.getUsername()) == 0) {
            throw stateChanged();
        }
        // 续借通知走发件箱，业务事务只写事件，异步投递
        outboxService.publishNotice(apply.getId(),
                apply.getApplicantId() != null ? apply.getApplicantId() : apply.getCreateBy(),
                "设备借用续借成功",
                "【" + apply.getEquipmentName() + "】已续借，新的应归还时间为 "
                        + formatMinute(newEndTime) + "。",
                apply.getSysOrgCode());
        stateLogService.record("APPLY", id, oldStatus, "RENEW", oldStatus, user, traceId);
        auditLogService.record(user, "APPLY_RENEW", "APPLY", id,
                applySnapshot(apply, oldStatus, oldEndTime), applySnapshot(apply, oldStatus, newEndTime), traceId);
        reservationService.sync(EqReservationService.RESOURCE_EQUIPMENT, apply.getEquipmentId(), id,
                apply.getStartTime(), newEndTime, num,
                LENT.equals(oldStatus)
                        ? org.jeecg.modules.eqkernel.entity.EqReservation.ACTIVE
                        : org.jeecg.modules.eqkernel.entity.EqReservation.CONFIRMED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordRemark(String id, String remark, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        EqApply apply = this.getById(id);
        if (apply == null) {
            throw new JeecgBootException("申请单不存在");
        }
        if (CANCELED.equals(apply.getStatus())) {
            throw new JeecgBootException("已取消的申请不能补录意见");
        }
        String oldRemark = apply.getApproveRemark();
        String safeRemark = remark == null ? "" : remark.trim();
        if (safeRemark.isEmpty()) {
            throw new JeecgBootException("请填写审批意见");
        }
        if (safeRemark.length() > MAX_REMARK_LENGTH) {
            throw new JeecgBootException("审批意见不能超过 " + MAX_REMARK_LENGTH + " 字");
        }

        if (PENDING.equals(apply.getStatus()) || SECOND.equals(apply.getStatus())) {
            apply.setApproveRemark(safeRemark);
        } else {
            // 已终结的单只追加，不覆盖历史结论
            String operator = user.getRealname() == null ? user.getUsername() : user.getRealname();
            String addition = "[代录 " + LocalDateTime.now().format(MINUTE_TIME) + " " + operator + "] " + safeRemark;
            String old = apply.getApproveRemark();
            String combined = (old == null || old.isEmpty()) ? addition : old + "\n" + addition;
            if (combined.length() > MAX_REMARK_TOTAL_LENGTH) {
                throw new JeecgBootException("审批意见累计过长，请精简后再代录");
            }
            apply.setApproveRemark(combined);
        }
        apply.setUpdateBy(user.getUsername());
        apply.setUpdateTime(new Date());
        // 只更新意见字段，并用当前状态做 CAS，避免把并发审批后的状态覆盖回旧值
        EqApply patch = new EqApply()
                .setApproveRemark(apply.getApproveRemark())
                .setUpdateBy(apply.getUpdateBy())
                .setUpdateTime(apply.getUpdateTime());
        boolean updated = this.update(patch, new QueryWrapper<EqApply>()
                .eq("id", id).eq("status", apply.getStatus()));
        if (!updated) {
            throw stateChanged();
        }
        auditLogService.record(user, "APPLY_REMARK", "APPLY", id,
                applySnapshot(apply, apply.getStatus(), apply.getEndTime(), oldRemark),
                applySnapshot(apply, apply.getStatus(), apply.getEndTime(), apply.getApproveRemark()),
                newTraceId());
    }

    @Override
    public Map<String, Integer> statusCount(String createBy, String applicantId, String orgPrefix) {
        QueryWrapper<EqApply> wrapper = new QueryWrapper<>();
        applyScope(wrapper, createBy, applicantId, orgPrefix);
        wrapper.select("status", "COUNT(*) AS cnt").groupBy("status");
        List<Map<String, Object>> rows = this.listMaps(wrapper);
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String status : new String[]{PENDING, APPROVED, REJECTED, LENT, RETURNED, OVERDUE, SECOND, CANCELED}) {
            result.put(status, 0);
        }
        for (Map<String, Object> row : rows) {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            if (status != null && cnt instanceof Number) {
                result.put(String.valueOf(status), ((Number) cnt).intValue());
            }
        }
        return result;
    }

    @Override
    public int countOnLoan(String equipmentId) {
        return nvl(applyMapper.countOnLoan(equipmentId));
    }

    @Override
    public int countActiveByEquipment(String equipmentId) {
        return nvl(applyMapper.countActiveByEquipment(equipmentId));
    }

    @Override
    public List<String> activeApplyNos(String equipmentId) {
        List<String> list = applyMapper.selectActiveApplyNos(equipmentId);
        return list == null ? Collections.emptyList() : list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markOverdue() {
        Date now = new Date();
        List<EqApply> list = this.list(new QueryWrapper<EqApply>()
                .in("status", LENT, OVERDUE)
                .lt("end_time", now));
        if (list.isEmpty()) {
            return 0;
        }
        int marked = applyMapper.markOverdueBatch(now);

        // 一次查出这批申请已有通知的最新时间，循环内只做内存比对：
        // 原来每条申请一次 selectCount，1000 条超期就是 1000 次查询。
        Map<String, Date> latestNotice = latestNoticeTime(list);
        for (EqApply apply : list) {
            // 续借后再次超期时，旧通知的 create_time 早于新的 end_time，会重新生成一条
            Date latest = latestNotice.get(apply.getId());
            if (latest != null && !latest.before(apply.getEndTime())) {
                continue;
            }
            EqNotice notice = new EqNotice();
            notice.setApplyId(apply.getId());
            notice.setUserId(apply.getApplicantId());
            notice.setTitle("设备借用超期提醒");
            notice.setContent("您申请的【" + apply.getEquipmentName() + "】应于 "
                    + formatMinute(apply.getEndTime())
                    + " 前归还，已超期，请尽快办理归还手续。");
            notice.setIsRead("0");
            notice.setCreateBy("system");
            notice.setCreateTime(now);
            notice.setSysOrgCode(apply.getSysOrgCode());
            notice.setDelFlag(0);
            noticeMapper.insert(notice);
        }
        log.info("[设备借用] 超期扫描完成，新标记 {} 条，检查 {} 条", marked, list.size());
        return marked;
    }

    /** 批量取这批申请已有通知的最新 create_time，key 为 applyId */
    private Map<String, Date> latestNoticeTime(List<EqApply> applies) {
        List<String> ids = applies.stream().map(EqApply::getId).collect(Collectors.toList());
        List<EqNotice> notices = noticeMapper.selectList(new QueryWrapper<EqNotice>()
                .select("apply_id", "create_time")
                .in("apply_id", ids));
        Map<String, Date> latest = new HashMap<>();
        for (EqNotice notice : notices) {
            if (notice.getApplyId() == null || notice.getCreateTime() == null) {
                continue;
            }
            Date old = latest.get(notice.getApplyId());
            if (old == null || notice.getCreateTime().after(old)) {
                latest.put(notice.getApplyId(), notice.getCreateTime());
            }
        }
        return latest;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int remindDueSoon() {
        Date now = new Date();
        Date deadline = new Date(now.getTime() + DAY);
        // 只提醒「已借出、24 小时内到期」的单；已超期由 markOverdue 负责，不重复打扰
        List<EqApply> list = this.list(new QueryWrapper<EqApply>()
                .eq("status", LENT)
                .gt("end_time", now)
                .le("end_time", deadline)
                .orderByAsc("end_time"));
        if (list.isEmpty()) {
            return 0;
        }
        Map<String, Date> latest = latestRemindTime(list);
        int sent = 0;
        for (EqApply apply : list) {
            Date remindFrom = new Date(apply.getEndTime().getTime() - DAY);
            Date last = latest.get(apply.getId());
            // 同一次借用只提醒一次；续借把 end_time 推后后，旧提醒早于新窗口起点，会重新提醒
            if (last != null && !last.before(remindFrom)) {
                continue;
            }
            EqNotice notice = new EqNotice();
            notice.setApplyId(apply.getId());
            notice.setUserId(apply.getApplicantId() != null ? apply.getApplicantId() : apply.getCreateBy());
            notice.setTitle(DUE_REMIND_TITLE);
            notice.setContent("您借用的【" + apply.getEquipmentName() + "】将于 "
                    + formatMinute(apply.getEndTime()) + " 到期，请按时归还；如需继续使用，可在借用申请中办理续借。");
            notice.setIsRead("0");
            notice.setCreateBy("system");
            notice.setCreateTime(now);
            notice.setSysOrgCode(apply.getSysOrgCode());
            notice.setDelFlag(0);
            noticeMapper.insert(notice);
            sent++;
        }
        log.info("[设备借用] 到期前提醒完成，新发送 {} 条，检查 {} 条", sent, list.size());
        return sent;
    }

    /** 批量取这批申请「到期提醒」通知的最新 create_time，key 为 applyId */
    private Map<String, Date> latestRemindTime(List<EqApply> applies) {
        List<String> ids = applies.stream().map(EqApply::getId).collect(Collectors.toList());
        List<EqNotice> notices = noticeMapper.selectList(new QueryWrapper<EqNotice>()
                .select("apply_id", "create_time")
                .eq("title", DUE_REMIND_TITLE)
                .in("apply_id", ids));
        Map<String, Date> latest = new HashMap<>();
        for (EqNotice notice : notices) {
            if (notice.getApplyId() == null || notice.getCreateTime() == null) {
                continue;
            }
            Date old = latest.get(notice.getApplyId());
            if (old == null || notice.getCreateTime().after(old)) {
                latest.put(notice.getApplyId(), notice.getCreateTime());
            }
        }
        return latest;
    }

    @Override
    public List<EqApply> listDueSoon(int hours, int limit, String createBy, String applicantId, String orgPrefix) {
        int safeHours = hours <= 0 ? 24 : Math.min(hours, 240);
        int safeLimit = limit <= 0 ? 5 : Math.min(limit, 50);
        Date now = new Date();
        Date deadline = new Date(now.getTime() + safeHours * 60L * 60L * 1000);
        QueryWrapper<EqApply> qw = new QueryWrapper<EqApply>()
                .eq("status", LENT)
                .gt("end_time", now)
                .le("end_time", deadline)
                .orderByAsc("end_time")
                .last("limit " + safeLimit);
        // 与列表数据范围一致
        applyScope(qw, createBy, applicantId, orgPrefix);
        return this.list(qw);
    }

    /**
     * 统一的申请数据范围过滤：
     * createBy 为空 → 全校；orgPrefix 非空 → 本院系（含下级）；orgPrefix 为空串 → 仅本人。
     * 本人口径同时认 create_by 与 applicant_id，兼容历史数据。
     */
    private void applyScope(QueryWrapper<EqApply> wrapper, String createBy, String applicantId, String orgPrefix) {
        if (createBy == null || createBy.isEmpty()) {
            return;
        }
        String applicant = applicantId == null || applicantId.isEmpty() ? createBy : applicantId;
        if (orgPrefix != null && !orgPrefix.isEmpty()) {
            wrapper.and(w -> w.likeRight("sys_org_code", orgPrefix)
                    .or().eq("create_by", createBy).or().eq("applicant_id", applicant));
        } else {
            wrapper.and(w -> w.eq("create_by", createBy).or().eq("applicant_id", applicant));
        }
    }

    /**
     * 提交与编辑共用的业务校验，返回设备实体
     *
     * @param applicantId    申请人ID，借用天数按申请人的角色规则计算
     * @param checkStartTime 是否校验开始时间不早于当前时间；编辑时仅在时间被改动时校验
     */
    private EqEquipment validateApply(EqApply apply, String excludeId, String applicantId, Date now, boolean checkStartTime) {
        if (apply == null) {
            throw new JeecgBootException("申请内容不能为空");
        }
        if (apply.getEquipmentId() == null || apply.getEquipmentId().isEmpty()) {
            throw new JeecgBootException("请选择要借用的设备");
        }
        if (apply.getStartTime() == null || apply.getEndTime() == null) {
            throw new JeecgBootException("请填写借用开始和结束时间");
        }
        if (!apply.getStartTime().before(apply.getEndTime())) {
            throw new JeecgBootException("结束时间必须晚于开始时间");
        }
        if (checkStartTime && apply.getStartTime().before(new Date(now.getTime() - START_TOLERANCE_MS))) {
            throw new JeecgBootException("借用开始时间不能早于当前时间");
        }
        if (apply.getPurpose() != null && apply.getPurpose().length() > MAX_PURPOSE_LENGTH) {
            throw new JeecgBootException("用途说明不能超过 " + MAX_PURPOSE_LENGTH + " 字");
        }
        // 校外人员/校友必须登记校内担保人，审批时据此追溯责任
        if (needGuarantor(applicantId)) {
            if (apply.getGuarantorName() == null || apply.getGuarantorName().trim().isEmpty()) {
                throw new JeecgBootException("校外人员/校友借用必须填写校内担保人姓名");
            }
            if (apply.getGuarantorName().trim().length() > 50) {
                throw new JeecgBootException("担保人姓名不能超过 50 字");
            }
            String phone = apply.getGuarantorPhone() == null ? "" : apply.getGuarantorPhone().trim();
            if (!phone.matches("^1[3-9]\\d{9}$")) {
                throw new JeecgBootException("请填写正确的担保人手机号");
            }
            apply.setGuarantorName(apply.getGuarantorName().trim());
            apply.setGuarantorPhone(phone);
            if (apply.getGuarantorDept() != null && apply.getGuarantorDept().trim().length() > 100) {
                throw new JeecgBootException("担保人单位不能超过 100 字");
            }
        }
        int num = apply.getNum() == null ? 1 : apply.getNum();
        if (num <= 0) {
            throw new JeecgBootException("借用数量必须大于 0");
        }
        apply.setNum(num);

        EqEquipment equipment = equipmentMapper.selectById(apply.getEquipmentId());
        if (equipment == null) {
            throw new JeecgBootException("设备不存在或已删除");
        }
        if (!"1".equals(equipment.getStatus())) {
            throw new JeecgBootException("该设备当前状态不可借用");
        }
        int total = equipment.getTotalNum() == null ? 1 : equipment.getTotalNum();
        if (total <= 0) {
            throw new JeecgBootException("设备总数量配置异常，请联系设备管理员");
        }
        int occupied = nvl(reservationService.sumOccupied(
                EqReservationService.RESOURCE_EQUIPMENT, apply.getEquipmentId(),
                apply.getStartTime(), apply.getEndTime(), excludeId));
        int usable = Math.max(total - occupied, 0);
        if (num > usable) {
            throw new JeecgBootException("该时段仅剩 " + usable + " 台可借，请调整数量或借用时间");
        }

        long applyDays = daysBetween(apply.getStartTime(), apply.getEndTime());
        int maxDays = maxDaysFor(applicantId);
        if (applyDays > maxDays) {
            throw new JeecgBootException("当前角色单次借用不得超过 " + maxDays + " 天，请缩短借用时间");
        }
        return equipment;
    }

    /** 查询用户角色编码 */
    private List<String> roleCodesOf(String userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<String> codes = applyMapper.selectRoleCodes(userId);
        return codes == null ? Collections.emptyList() : codes;
    }

    /** 查询用户命中的角色规则：多角色取最严格的一条 */
    private List<EqRoleRule> rulesOf(String userId) {
        List<String> codes = roleCodesOf(userId);
        if (codes.isEmpty()) {
            return Collections.emptyList();
        }
        return roleRuleMapper.selectList(new QueryWrapper<EqRoleRule>().in("role_code", codes));
    }

    /** 当前用户单次可借最长天数：多角色取最小值，未配置按最严口径且不超过 30 天 */
    private int maxDaysFor(String userId) {
        List<EqRoleRule> rules = rulesOf(userId);
        if (rules.isEmpty()) {
            log.warn("[设备借用] 用户 {} 未匹配到角色规则，按默认 {} 天处理", userId, DEFAULT_MAX_DAYS);
            return DEFAULT_MAX_DAYS;
        }
        int max = MAX_HARD_LIMIT;
        for (EqRoleRule rule : rules) {
            if (rule.getMaxDays() != null && rule.getMaxDays() > 0) {
                max = Math.min(max, rule.getMaxDays());
            }
        }
        return Math.min(max, MAX_HARD_LIMIT);
    }

    /** 当前用户是否被角色规则强制二级审批 */
    private boolean needDeptApproval(String userId) {
        for (EqRoleRule rule : rulesOf(userId)) {
            if (rule.getNeedDeptApproval() != null && rule.getNeedDeptApproval() == 1) {
                return true;
            }
        }
        return false;
    }

    /** 当前用户是否被角色规则要求登记校内担保人 */
    private boolean needGuarantor(String userId) {
        for (EqRoleRule rule : rulesOf(userId)) {
            if (rule.getNeedGuarantor() != null && rule.getNeedGuarantor() == 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * 是否允许续借：多角色时任一角色允许即可续借；未匹配到角色规则时不额外限制
     * （续借按钮本身还受 eqapply:eq_apply:renew 权限位控制）。
     */
    private boolean renewAllowed(String userId) {
        List<EqRoleRule> rules = rulesOf(userId);
        if (rules.isEmpty()) {
            return true;
        }
        List<Integer> flags = rules.stream().map(EqRoleRule::getAllowRenew).collect(Collectors.toList());
        return EqBizRules.renewAllowed(flags);
    }

    /** 天数统一向上取整，避免提交与审批口径不一致 */
    private long daysBetween(Date from, Date to) {
        return (long) Math.ceil((to.getTime() - from.getTime()) / (double) DAY);
    }

    /**
     * 设备状态不可用时的提示语：把“维修中/停用/报废”说清楚，并给出可执行指引，
     * 避免设备报修后已通过的单据卡住却不知如何处理。
     */
    private String deviceUnavailableMessage(EqEquipment equipment, String action) {
        String status = equipment == null ? null : equipment.getStatus();
        String reason;
        if (equipment == null) {
            reason = "设备记录已不存在";
        } else if ("2".equals(status)) {
            reason = "该设备正在维修中";
        } else if ("3".equals(status)) {
            reason = "该设备已停用";
        } else if ("4".equals(status)) {
            reason = "该设备已报废";
        } else {
            reason = "该设备当前不可用";
        }
        return reason + "，" + action + "（维修中可等验收完成后再办理，或由申请人取消申请）";
    }

    /**
     * 当前用户是否为该申请的提交人。
     * 优先按 applicant_id 判断；历史数据 applicant_id 为空时回退到 create_by（用户名），
     * 两者都没有才算“无主单”，不做放行，避免取消/续借/自审批校验被空值绕过。
     */
    private boolean isOwner(EqApply apply, LoginUser user) {
        if (apply == null || user == null) {
            return false;
        }
        if (apply.getApplicantId() != null) {
            return apply.getApplicantId().equals(user.getId());
        }
        return apply.getCreateBy() != null && apply.getCreateBy().equals(user.getUsername());
    }

    /** 一级审批人与当前用户是否同一人：优先用 ID，历史数据回退到姓名 */
    private boolean isSameAsFirstApprover(EqApply apply, LoginUser user) {
        if (apply.getFirstApproverId() != null) {
            return apply.getFirstApproverId().equals(user.getId());
        }
        return apply.getApprover() != null && apply.getApprover().equals(user.getRealname());
    }

    private JeecgBootException stateChanged() {
        return new JeecgBootException("单据状态已变更，请刷新后重试");
    }

    private String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private Map<String, Object> applySnapshot(EqApply apply, String status) {
        return applySnapshot(apply, status, apply.getEndTime(), apply.getApproveRemark());
    }

    private Map<String, Object> applySnapshot(EqApply apply, String status, Date endTime) {
        return applySnapshot(apply, status, endTime, apply.getApproveRemark());
    }

    private Map<String, Object> applySnapshot(EqApply apply, String status, Date endTime, String approveRemark) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", apply.getId());
        snapshot.put("status", status);
        snapshot.put("equipmentId", apply.getEquipmentId());
        snapshot.put("num", apply.getNum());
        snapshot.put("applicantId", apply.getApplicantId());
        snapshot.put("approver", apply.getApprover());
        snapshot.put("endTime", endTime);
        snapshot.put("approveRemark", approveRemark);
        snapshot.put("updateBy", apply.getUpdateBy());
        snapshot.put("updateTime", apply.getUpdateTime());
        return snapshot;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private String nextApplyNo() {
        return "JY" + LocalDateTime.now().format(APPLY_NO_TIME)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String formatMinute(Date date) {
        if (date == null) {
            return "—";
        }
        return Instant.ofEpochMilli(date.getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
                .format(MINUTE_TIME);
    }
}
