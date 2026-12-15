package org.jeecg.modules.eqstocktake.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqstocktake.entity.EqStocktake;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_stocktake
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqStocktakeMapper extends BaseMapper<EqStocktake> {

    /** 已录入实盘的条目数 */
    @Select("SELECT COUNT(*) FROM eq_stocktake_item WHERE del_flag = 0 AND stocktake_id = #{stocktakeId} AND result <> '0'")
    int countChecked(@Param("stocktakeId") String stocktakeId);

    /** 按分类名称找分类 ID */
    @Select("SELECT id FROM eq_category WHERE del_flag = 0 AND category_name = #{name} LIMIT 1")
    String findCategoryId(@Param("name") String name);

    /** 完成盘点 CAS：只有“进行中”的任务能写入完成汇总，避免重复提交重复调整库存 */
    @Update("UPDATE eq_stocktake SET status = '1', normal_count = #{task.normalCount}, " +
            "profit_count = #{task.profitCount}, loss_count = #{task.lossCount}, " +
            "total_count = #{task.totalCount}, operator = #{task.operator}, " +
            "finish_time = #{task.finishTime}, update_by = #{task.updateBy}, update_time = #{task.updateTime} " +
            "WHERE id = #{task.id} AND status = '0' AND del_flag = 0")
    int casFinish(@Param("task") EqStocktake task);
}
