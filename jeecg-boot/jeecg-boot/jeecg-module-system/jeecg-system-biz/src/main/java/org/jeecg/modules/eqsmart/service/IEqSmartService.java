package org.jeecg.modules.eqsmart.service;

import java.util.Map;

import org.jeecg.common.api.vo.Result;

/**
 * 智配方案业务接口。
 */
public interface IEqSmartService {

    /** 固定 6 个场景模板 + 默认日期（明天） */
    Result<Map<String, Object>> scenes();

    /**
     * 按场景/日期/时段/人数生成设备组合 + 场地推荐 + 缺口与替代方案。
     * 非法参数返回 Result.error（success=false，中文提示）。
     */
    Result<Map<String, Object>> match(String sceneKey, String date, String start, String end, Integer people);
}
