package org.jeecg.modules.eqconsumable.service;

import java.util.List;

import org.jeecg.modules.eqconsumable.entity.EqConsumable;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 耗材台账
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqConsumableService extends IService<EqConsumable> {

    /** 低库存耗材 */
    List<EqConsumable> listLowStock();
}
