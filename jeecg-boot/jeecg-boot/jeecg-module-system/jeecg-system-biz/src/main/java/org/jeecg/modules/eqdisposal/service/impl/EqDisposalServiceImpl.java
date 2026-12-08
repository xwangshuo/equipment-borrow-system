package org.jeecg.modules.eqdisposal.service.impl;

import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.concurrent.ThreadLocalRandom;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqcommon.constant.EqDisposalStatus;
import org.jeecg.modules.eqcommon.rule.EqBizRules;
import org.jeecg.modules.eqdisposal.entity.EqDisposal;
import org.jeecg.modules.eqdisposal.mapper.EqDisposalMapper;
import org.jeecg.modules.eqdisposal.service.IEqDisposalService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 资产报废业务实现
 * 状态：0待鉴定 1已批准 2已驳回 3已处置
 *
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Slf4j
@Service
public class EqDisposalServiceImpl extends ServiceImpl<EqDisposalMapper, EqDisposal> implements IEqDisposalService {

    private static final String PENDING = EqDisposalStatus.PENDING;
    private static final String APPROVED = EqDisposalStatus.APPROVED;
    private static final String REJECTED = EqDisposalStatus.REJECTED;
    private static final String DISPOSED = EqDisposalStatus.DISPOSED;
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private EqDisposalMapper disposalMapper;
    @Autowired
    private IEqEquipmentService equipmentService;
    @Autowired
    private IEqApplyService eqApplyService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqDisposal submit(EqDisposal disposal, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (disposal == null || disposal.getEquipmentId() == null || disposal.getEquipmentId().isEmpty()) {
            throw new JeecgBootException("请选择报废设备");
        }
        if (disposal.getReason() == null || disposal.getReason().trim().isEmpty()) {
            throw new JeecgBootException("请填写报废原因");
        }
        EqEquipment equipment = equipmentService.getById(disposal.getEquipmentId());
        if (equipment == null) {
            throw new JeecgBootException("设备不存在或已删除");
        }
        int num = disposal.getNum() == null ? 1 : disposal.getNum();
        if (num <= 0) {
            throw new JeecgBootException("报废数量必须大于 0");
        }
        int total = equipment.getTotalNum() == null ? 0 : equipment.getTotalNum();
        if (num > total) {
            throw new JeecgBootException("报废数量超过设备总量 " + total);
        }
        // 可处置数 = 总量 - 在借：报废只处理在库资产，不能用“整台报废”以外的规则绕过，
        // 否则会出现“处置后总量 5 台、在借仍 8 台”的负库存口径。
        int onLoan = eqApplyService.countOnLoan(equipment.getId());
        int disposable = EqBizRules.disposable(total, onLoan);
        if (num > disposable) {
            throw new JeecgBootException("该设备现有 " + onLoan + " 台在借，本次最多可报废 " + disposable + " 台");
        }
        disposal.setId(null);
        disposal.setDisposalNo(nextNo());
        disposal.setEquipmentName(equipment.getEquipmentName());
        disposal.setNum(num);
        disposal.setStatus(PENDING);
        disposal.setAppraiser(null);
        disposal.setAppraiseTime(null);
        disposal.setApprover(null);
        disposal.setApproveTime(null);
        disposal.setApproveRemark(null);
        disposal.setFinishTime(null);
        disposal.setCreateBy(user.getUsername());
        disposal.setCreateTime(new Date());
        disposal.setUpdateBy(null);
        disposal.setUpdateTime(null);
        disposal.setSysOrgCode(user.getOrgCode());
        disposal.setDelFlag(0);
        this.save(disposal);
        return disposal;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appraise(String id, boolean pass, String remark, LoginUser user) {
        requireUser(user);
        EqDisposal db = requireDisposal(id);
        if (!PENDING.equals(db.getStatus())) {
            throw new JeecgBootException("只有待鉴定的报废单可以鉴定");
        }
        db.setStatus(pass ? APPROVED : REJECTED);
        db.setAppraiser(user.getRealname());
        db.setAppraiseTime(new Date());
        db.setApproveRemark(remark == null ? "" : remark);
        db.setUpdateBy(user.getUsername());
        db.setUpdateTime(new Date());
        this.updateById(db);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dispose(String id, LoginUser user) {
        requireUser(user);
        EqDisposal db = requireDisposal(id);
        if (!APPROVED.equals(db.getStatus())) {
            throw new JeecgBootException("只有已批准的报废单可以处置");
        }
        int onLoan = eqApplyService.countOnLoan(db.getEquipmentId());
        EqEquipment equipment = equipmentService.getById(db.getEquipmentId());
        if (equipment == null) {
            throw new JeecgBootException("设备不存在或已删除，报废无法完成");
        }
        int total = equipment.getTotalNum() == null ? 0 : equipment.getTotalNum();
        int disposable = EqBizRules.disposable(total, onLoan);
        if (db.getNum() == null || db.getNum() <= 0) {
            throw new JeecgBootException("报废数量异常，请重新提交报废单");
        }
        // 处置前重新校验：提交后设备可能又被借出，不能沿用提交时的快照
        if (db.getNum() > disposable) {
            throw new JeecgBootException("当前在借 " + onLoan + " 台，最多可处置 " + disposable + " 台，请先催还后再处置");
        }
        int updated = disposalMapper.deductTotal(db.getEquipmentId(), db.getNum(), onLoan);
        if (updated == 0) {
            throw new JeecgBootException("设备不存在，报废无法完成");
        }
        disposalMapper.markScrapped(db.getEquipmentId());
        db.setStatus(DISPOSED);
        db.setFinishTime(new Date());
        db.setUpdateBy(user.getUsername());
        db.setUpdateTime(new Date());
        this.updateById(db);
    }

    private EqDisposal requireDisposal(String id) {
        EqDisposal db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("报废单不存在或已删除");
        }
        return db;
    }

    private void requireUser(LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
    }

    private String nextNo() {
        for (int i = 0; i < 3; i++) {
            String no = "BF" + java.time.LocalDateTime.now().format(NO_TIME)
                    + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (this.count(new QueryWrapper<EqDisposal>().eq("disposal_no", no)) == 0) {
                return no;
            }
        }
        throw new JeecgBootException("报废单号生成冲突，请稍后重试");
    }
}
