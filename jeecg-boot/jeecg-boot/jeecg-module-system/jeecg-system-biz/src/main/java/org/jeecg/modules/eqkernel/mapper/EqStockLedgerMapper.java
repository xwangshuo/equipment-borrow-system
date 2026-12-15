package org.jeecg.modules.eqkernel.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.eqkernel.entity.EqStockLedger;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface EqStockLedgerMapper extends BaseMapper<EqStockLedger> {

    /** 某设备的总量凭证合计，用于与 eq_equipment.total_num 对账 */
    @Select("SELECT IFNULL(SUM(total_delta), 0) FROM eq_stock_ledger WHERE equipment_id = #{equipmentId}")
    int sumTotalDelta(@Param("equipmentId") String equipmentId);

    /** 某设备的可借量凭证合计，用于与 eq_equipment.available_num 对账 */
    @Select("SELECT IFNULL(SUM(available_delta), 0) FROM eq_stock_ledger WHERE equipment_id = #{equipmentId}")
    int sumAvailableDelta(@Param("equipmentId") String equipmentId);
}
