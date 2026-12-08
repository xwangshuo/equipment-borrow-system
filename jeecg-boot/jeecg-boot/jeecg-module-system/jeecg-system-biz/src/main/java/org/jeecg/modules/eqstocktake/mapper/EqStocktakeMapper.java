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
}
