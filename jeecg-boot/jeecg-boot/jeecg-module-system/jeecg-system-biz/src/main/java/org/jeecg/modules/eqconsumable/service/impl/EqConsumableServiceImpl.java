package org.jeecg.modules.eqconsumable.service.impl;

import java.util.List;

import org.jeecg.modules.eqconsumable.entity.EqConsumable;
import org.jeecg.modules.eqconsumable.mapper.EqConsumableMapper;
import org.jeecg.modules.eqconsumable.service.IEqConsumableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 耗材台账业务实现
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Service
public class EqConsumableServiceImpl extends ServiceImpl<EqConsumableMapper, EqConsumable> implements IEqConsumableService {

    @Autowired
    private EqConsumableMapper consumableMapper;

    @Override
    public List<EqConsumable> listLowStock() {
        return consumableMapper.listLowStock();
    }
}
