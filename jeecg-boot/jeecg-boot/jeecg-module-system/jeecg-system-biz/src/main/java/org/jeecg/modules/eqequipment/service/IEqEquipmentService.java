package org.jeecg.modules.eqequipment.service;

import org.jeecg.modules.eqequipment.entity.EqEquipment;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: eq_equipment
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
public interface IEqEquipmentService extends IService<EqEquipment> {

    /**
     * 锁定设备行并返回锁内最新数据。
     * 报废、盘点、归还等会改动库存的入口必须先调用本方法，保证“读总量/在借数”和“写库存”在同一把行锁内。
     *
     * @param id 设备 ID
     * @return 锁内最新设备；不存在或已删除返回 null
     */
    EqEquipment lockAndGet(String id);

}
