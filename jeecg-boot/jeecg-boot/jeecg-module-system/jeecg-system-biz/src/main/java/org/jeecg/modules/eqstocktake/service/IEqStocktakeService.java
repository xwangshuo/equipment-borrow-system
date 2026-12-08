package org.jeecg.modules.eqstocktake.service;

import java.util.List;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqstocktake.entity.EqStocktake;
import org.jeecg.modules.eqstocktake.entity.EqStocktakeItem;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 盘点业务接口
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqStocktakeService extends IService<EqStocktake> {

    /** 创建盘点任务并按范围自动生成明细 */
    EqStocktake createTask(EqStocktake task, LoginUser user);

    /** 盘点明细 */
    List<EqStocktakeItem> listItems(String stocktakeId);

    /** 录入某一项的实盘数量 */
    void recordItem(String itemId, Integer actualNum, String remark, LoginUser user);

    /** 完成盘点：汇总差异并同步设备台账 */
    void finish(String stocktakeId, LoginUser user);

    /** 已录入实盘的条目数 */
    int countChecked(String stocktakeId);
}
