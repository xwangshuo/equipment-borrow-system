package org.jeecg.modules.eqkernel.service;

import java.util.Date;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.mapper.EqEquipmentMapper;
import org.jeecg.modules.eqkernel.entity.EqStockLedger;
import org.jeecg.modules.eqkernel.mapper.EqStockLedgerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

/**
 * 库存凭证入口：业务操作完成后调用，用锁内 before 快照和当前 after 快照生成一条只追加凭证。
 * 同一业务单据 + 同一动作只允许一条（唯一键兜底），重复调用会被忽略。
 */
@Slf4j
@Service
public class EqStockLedgerService {

    @Autowired
    private EqStockLedgerMapper ledgerMapper;
    @Autowired
    private EqEquipmentMapper equipmentMapper;

    public void recordChange(String equipmentId, String movementType, String refType, String refId,
                             LoginUser actor, EqEquipment before, String traceId) {
        if (equipmentId == null || before == null) {
            return;
        }
        ensureInit(equipmentId, before, actor == null ? null : actor.getId(), traceId);
        EqEquipment after = equipmentMapper.selectById(equipmentId);
        if (after == null) {
            throw new JeecgBootException("库存凭证写入失败：设备不存在 " + equipmentId);
        }
        int beforeTotal = nvl(before.getTotalNum());
        int beforeAvailable = nvl(before.getAvailableNum());
        int afterTotal = nvl(after.getTotalNum());
        int afterAvailable = nvl(after.getAvailableNum());
        int totalDelta = afterTotal - beforeTotal;
        int availableDelta = afterAvailable - beforeAvailable;
        if (totalDelta == 0 && availableDelta == 0) {
            return;
        }
        EqStockLedger ledger = new EqStockLedger()
                .setEquipmentId(equipmentId)
                .setMovementType(movementType)
                .setRefType(refType)
                .setRefId(refId)
                .setTotalDelta(totalDelta)
                .setAvailableDelta(availableDelta)
                .setBeforeTotal(beforeTotal)
                .setAfterTotal(afterTotal)
                .setBeforeAvailable(beforeAvailable)
                .setAfterAvailable(afterAvailable)
                .setOperatorId(actor == null ? null : actor.getId())
                .setTraceId(traceId)
                .setOccurredAt(new Date());
        try {
            ledgerMapper.insert(ledger);
        } catch (DuplicateKeyException e) {
            log.debug("[库存凭证] 重复写入已忽略 refType={} refId={} type={} eq={}",
                    refType, refId, movementType, equipmentId);
        }
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    /** 新建设备时立刻记一笔 INIT，保证从第一天起就有账可对 */
    public void recordInit(EqEquipment equipment) {
        if (equipment == null || equipment.getId() == null) {
            return;
        }
        insertInit(equipment.getId(), nvl(equipment.getTotalNum()), nvl(equipment.getAvailableNum()), null, null);
    }

    /**
     * 历史设备第一次产生库存动作时补一笔 INIT：以动作前快照作为期初，
     * 这样不需要停机跑全量回填，也能保证后续 SUM(ledger) = 当前台账。
     */
    private void ensureInit(String equipmentId, EqEquipment before, String operatorId, String traceId) {
        insertInit(equipmentId, nvl(before.getTotalNum()), nvl(before.getAvailableNum()), operatorId, traceId);
    }

    private void insertInit(String equipmentId, int total, int available, String operatorId, String traceId) {
        EqStockLedger init = new EqStockLedger()
                .setEquipmentId(equipmentId)
                .setMovementType("INIT")
                .setRefType("INIT")
                .setRefId(equipmentId)
                .setTotalDelta(total)
                .setAvailableDelta(available)
                .setBeforeTotal(0)
                .setAfterTotal(total)
                .setBeforeAvailable(0)
                .setAfterAvailable(available)
                .setOperatorId(operatorId)
                .setTraceId(traceId)
                .setOccurredAt(new Date())
                .setRemark("期初库存");
        try {
            ledgerMapper.insert(init);
        } catch (DuplicateKeyException e) {
            log.debug("[库存凭证] 期初已存在，忽略 eq={}", equipmentId);
        }
    }
}
