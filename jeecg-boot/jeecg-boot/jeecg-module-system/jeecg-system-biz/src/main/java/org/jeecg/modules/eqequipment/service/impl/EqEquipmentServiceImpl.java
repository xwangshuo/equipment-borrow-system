package org.jeecg.modules.eqequipment.service.impl;

import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.mapper.EqEquipmentMapper;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: eq_equipment
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Service
public class EqEquipmentServiceImpl extends ServiceImpl<EqEquipmentMapper, EqEquipment> implements IEqEquipmentService {

    @Autowired
    private EqStockLedgerService stockLedgerService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(EqEquipment entity) {
        boolean saved = super.save(entity);
        if (saved) {
            stockLedgerService.recordInit(entity);
        }
        return saved;
    }

    @Override
    public EqEquipment lockAndGet(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        String locked = baseMapper.lockById(id);
        if (locked == null) {
            return null;
        }
        return getById(id);
    }

}
