package org.jeecg.modules.eqrepair.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.entity.EqApply;
import org.jeecg.modules.eqapply.mapper.EqApplyMapper;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.mapper.EqEquipmentMapper;
import org.jeecg.modules.eqnotice.entity.EqNotice;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.jeecg.modules.eqrepair.entity.EqRepair;
import org.jeecg.modules.eqrepair.mapper.EqRepairMapper;
import org.jeecg.modules.eqrepair.service.IEqRepairService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: eq_repair
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.2
 */
@Slf4j
@Service
public class EqRepairServiceImpl extends ServiceImpl<EqRepairMapper, EqRepair> implements IEqRepairService {

    @Autowired
    private EqApplyMapper applyMapper;
    @Autowired
    private EqEquipmentMapper equipmentMapper;
    @Autowired
    private EqNoticeMapper noticeMapper;

    /**
     * 维修建档：统一由服务端落状态与日期，并把“正常”设备置为“维修中”。
     * 同一设备不允许同时存在两张未验收的维修单，否则验收时的设备恢复判断会失真。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqRepair register(EqRepair repair, LoginUser user) {
        if (repair == null || repair.getEquipmentId() == null || repair.getEquipmentId().isEmpty()) {
            throw new JeecgBootException("请选择要维修的设备");
        }
        EqEquipment equipment = equipmentMapper.selectById(repair.getEquipmentId());
        if (equipment == null) {
            throw new JeecgBootException("设备不存在或已删除，请刷新后重选");
        }
        if (this.baseMapper.countOpenByEquipment(repair.getEquipmentId()) > 0) {
            throw new JeecgBootException("该设备已有未验收的维修单，请先在维修记录里处理完");
        }
        repair.setId(null);
        repair.setStatus("0");
        repair.setFinishTime(null);
        repair.setUpdateBy(null);
        repair.setUpdateTime(null);
        // 归属与审计字段不接受请求体传值，置空后由填充拦截器写入当前登录人
        repair.setCreateBy(null);
        repair.setCreateTime(null);
        repair.setSysOrgCode(null);
        repair.setDelFlag(0);
        if (repair.getRepairDate() == null) {
            repair.setRepairDate(new Date());
        }
        this.save(repair);
        // 报修即停借：审批/借出都会校验设备状态必须为“正常”
        int rows = equipmentMapper.markUnderRepair(repair.getEquipmentId());
        if (rows > 0) {
            log.info("[设备维修] 建档后设备置为维修中 equipmentId={}", repair.getEquipmentId());
        }
        notifyInFlightApplies(repair.getEquipmentId(), equipment.getEquipmentName());
        return repair;
    }

    /**
     * 设备报修后，把该设备上「已通过 / 待二级审批」但还没借出的申请通知到人，
     * 避免单据一直卡在待借出却没人知道原因（设备维修中无法借出）。
     */
    private void notifyInFlightApplies(String equipmentId, String equipmentName) {
        List<EqApply> inFlight = applyMapper.selectList(new QueryWrapper<EqApply>()
                .in("status", "1", "6")
                .eq("equipment_id", equipmentId));
        if (inFlight.isEmpty()) {
            return;
        }
        Date now = new Date();
        String name = equipmentName == null ? "" : equipmentName;
        int sent = 0;
        for (EqApply apply : inFlight) {
            // 接收人为空会被当成全员公告，历史无主单跳过
            if (apply.getApplicantId() == null || apply.getApplicantId().isEmpty()) {
                continue;
            }
            EqNotice notice = new EqNotice();
            notice.setApplyId(apply.getId());
            notice.setUserId(apply.getApplicantId());
            notice.setTitle("设备维修通知");
            notice.setContent("您申请的设备「" + name + "」已进入维修，暂时无法借出。"
                    + "请等待维修验收完成后再办理，或取消该申请后重新选择设备。");
            notice.setIsRead("0");
            notice.setCreateBy("system");
            notice.setCreateTime(now);
            noticeMapper.insert(notice);
            sent++;
        }
        log.info("[设备维修] 已通知 {} 条在途申请 equipmentId={}", sent, equipmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean assignHandler(String id, String handler, LoginUser user) {
        return this.baseMapper.assignHandler(id, handler, user == null ? null : user.getUsername()) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(String id, BigDecimal cost, String handler, LoginUser user) {
        EqRepair db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("未找到对应维修记录");
        }
        if (!"0".equals(db.getStatus())) {
            throw new JeecgBootException("只有待维修的维修单可以登记完工");
        }
        int rows = this.baseMapper.finishRepair(id, new Date(), cost, handler,
                user == null ? null : user.getUsername());
        if (rows == 0) {
            throw new JeecgBootException("单据状态已变更，请刷新后重试");
        }
    }

    /**
     * 删除维修单：只允许删未完工的单（已完工/已验收要留审计），删完若设备没有其他未验收单则恢复为正常。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRepair(String id, LoginUser user) {
        doDeleteRepair(id, user);
    }

    /**
     * 批量删除：先全量校验再统一删除，避免中途失败导致前面几条已提交、后面没删的“半截”结果。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRepairs(List<String> ids, LoginUser user) {
        if (ids == null || ids.isEmpty()) {
            throw new JeecgBootException("缺少要删除的维修单");
        }
        for (String id : ids) {
            EqRepair db = this.getById(id);
            if (db == null) {
                throw new JeecgBootException("未找到对应维修记录，请刷新后重试");
            }
            if (!"0".equals(db.getStatus())) {
                throw new JeecgBootException("存在已完工或已验收的维修单，不能批量删除，请先确认勾选项");
            }
        }
        for (String id : ids) {
            doDeleteRepair(id, user);
        }
    }

    private void doDeleteRepair(String id, LoginUser user) {
        EqRepair db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("未找到对应维修记录");
        }
        if (!"0".equals(db.getStatus())) {
            throw new JeecgBootException("只有未完工的维修单可以删除，已完工或已验收的记录需保留审计");
        }
        this.removeById(id);

        String equipmentId = db.getEquipmentId();
        if (equipmentId == null || equipmentId.isEmpty()) {
            return;
        }
        if (this.baseMapper.countOpenByEquipment(equipmentId) > 0) {
            return;
        }
        int onLoan = nvl(applyMapper.countOnLoan(equipmentId));
        int rows = equipmentMapper.restoreNormalAfterRepair(equipmentId, onLoan);
        if (rows > 0) {
            log.info("[设备维修] 误建单删除，设备恢复为正常 equipmentId={} 在借={}", equipmentId, onLoan);
        }
    }

    /**
     * 维修验收：状态改为已验收，并在该设备没有其他未验收维修单时自动恢复为“正常”。
     * 恢复走条件更新（仅 status=2 生效），不会覆盖并发的人工报废/停用调整。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(String id, LoginUser user) {
        EqRepair db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("未找到对应维修记录");
        }
        if (!"1".equals(db.getStatus())) {
            throw new JeecgBootException("只有已完工的维修单可以验收");
        }
        // 条件更新：并发重复验收只有一个生效
        int accepted = this.baseMapper.acceptRepair(id, user == null ? null : user.getUsername());
        if (accepted == 0) {
            throw new JeecgBootException("单据状态已变更，请刷新后重试");
        }

        if (db.getEquipmentId() == null || db.getEquipmentId().isEmpty()) {
            return;
        }
        if (this.baseMapper.countOpenByEquipment(db.getEquipmentId()) > 0) {
            return;
        }
        int onLoan = nvl(applyMapper.countOnLoan(db.getEquipmentId()));
        int rows = equipmentMapper.restoreNormalAfterRepair(db.getEquipmentId(), onLoan);
        if (rows > 0) {
            log.info("[设备维修] 验收通过，设备自动恢复为正常 equipmentId={} 在借={}", db.getEquipmentId(), onLoan);
        }
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
