package org.jeecg.modules.eqtransfer.service.impl;

import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.concurrent.ThreadLocalRandom;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.eqtransfer.entity.EqTransfer;
import org.jeecg.modules.eqtransfer.mapper.EqTransferMapper;
import org.jeecg.modules.eqtransfer.service.IEqTransferService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 资产调拨业务实现
 * 状态：0待审批 1已通过 2已驳回 3已完成
 *
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Slf4j
@Service
public class EqTransferServiceImpl extends ServiceImpl<EqTransferMapper, EqTransfer> implements IEqTransferService {

    private static final String PENDING = "0";
    private static final String APPROVED = "1";
    private static final String REJECTED = "2";
    private static final String FINISHED = "3";
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private EqTransferMapper transferMapper;
    @Autowired
    private IEqEquipmentService equipmentService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqTransfer submit(EqTransfer transfer, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (transfer == null || transfer.getEquipmentId() == null || transfer.getEquipmentId().isEmpty()) {
            throw new JeecgBootException("请选择调拨设备");
        }
        if (transfer.getToLocation() == null || transfer.getToLocation().trim().isEmpty()) {
            throw new JeecgBootException("请填写调入位置");
        }
        EqEquipment equipment = equipmentService.getById(transfer.getEquipmentId());
        if (equipment == null) {
            throw new JeecgBootException("设备不存在或已删除");
        }
        int num = transfer.getNum() == null ? 1 : transfer.getNum();
        if (num <= 0) {
            throw new JeecgBootException("调拨数量必须大于 0");
        }
        if (num > equipment.getTotalNum()) {
            throw new JeecgBootException("调拨数量超过设备总量 " + equipment.getTotalNum());
        }
        transfer.setId(null);
        transfer.setTransferNo(nextNo());
        transfer.setEquipmentName(equipment.getEquipmentName());
        transfer.setFromLocation(equipment.getLocation());
        transfer.setNum(num);
        if (transfer.getToDept() != null) {
            transfer.setToDept(transfer.getToDept().trim());
        }
        transfer.setStatus(PENDING);
        transfer.setApprover(null);
        transfer.setApproveTime(null);
        transfer.setApproveRemark(null);
        transfer.setOperator(null);
        transfer.setFinishTime(null);
        transfer.setCreateBy(user.getUsername());
        transfer.setCreateTime(new Date());
        transfer.setUpdateBy(null);
        transfer.setUpdateTime(null);
        transfer.setSysOrgCode(user.getOrgCode());
        transfer.setDelFlag(0);
        this.save(transfer);
        return transfer;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(String id, boolean pass, String remark, LoginUser user) {
        requireUser(user);
        EqTransfer db = requireTransfer(id);
        if (!PENDING.equals(db.getStatus())) {
            throw new JeecgBootException("只有待审批的调拨单可以审批");
        }
        db.setStatus(pass ? APPROVED : REJECTED);
        db.setApprover(user.getRealname());
        db.setApproveTime(new Date());
        db.setApproveRemark(remark == null ? "" : remark);
        db.setUpdateBy(user.getUsername());
        db.setUpdateTime(new Date());
        this.updateById(db);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(String id, LoginUser user) {
        requireUser(user);
        EqTransfer db = requireTransfer(id);
        if (!APPROVED.equals(db.getStatus())) {
            throw new JeecgBootException("只有已通过的调拨单可以经办完成");
        }
        int updated = transferMapper.updateLocation(db.getEquipmentId(), db.getToLocation());
        if (updated == 0) {
            throw new JeecgBootException("设备不存在，调拨无法完成");
        }
        db.setStatus(FINISHED);
        db.setOperator(user.getRealname());
        db.setFinishTime(new Date());
        db.setUpdateBy(user.getUsername());
        db.setUpdateTime(new Date());
        this.updateById(db);
    }

    private EqTransfer requireTransfer(String id) {
        EqTransfer db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("调拨单不存在或已删除");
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
            String no = "DB" + java.time.LocalDateTime.now().format(NO_TIME)
                    + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (this.count(new QueryWrapper<EqTransfer>().eq("transfer_no", no)) == 0) {
                return no;
            }
        }
        throw new JeecgBootException("调拨单号生成冲突，请稍后重试");
    }
}
