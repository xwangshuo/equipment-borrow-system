package org.jeecg.modules.eqstocktake.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqstocktake.entity.EqStocktakeItem;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_stocktake_item
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqStocktakeItemMapper extends BaseMapper<EqStocktakeItem> {

    /**
     * 按盘点差异调整设备台账总量：
     * 盘盈增加、盘亏减少，同时按"调整后总量 - 在借数"重算可借量，总量不足时兜底为 0。
     * 注意：MySQL 单条 UPDATE 中 total_num 已被前一个赋值更新，此处直接用新值计算，不再重复加减 diff。
     */
    @Update("UPDATE eq_equipment SET total_num = GREATEST(total_num + #{diff}, 0), " +
            "available_num = CASE WHEN status = '1' THEN GREATEST(total_num - #{onLoan}, 0) ELSE 0 END, " +
            "update_time = NOW() WHERE id = #{equipmentId} AND del_flag = 0")
    int adjustTotal(@Param("equipmentId") String equipmentId, @Param("diff") Integer diff, @Param("onLoan") Integer onLoan);
}
