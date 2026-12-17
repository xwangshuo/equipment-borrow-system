package org.jeecg.modules.eqsmart.controller;

import java.util.Map;

import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.eqsmart.service.IEqSmartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 智配方案 EqSmart：说出场景/时间/人数，自动生成设备组合 + 场地推荐 + 缺口与替代方案。
 * 登录即可访问，不挂额外权限位。
 */
@Tag(name = "eq_smart")
@RestController
@RequestMapping("/eqsmart/eqSmart")
public class EqSmartController {

    @Autowired
    private IEqSmartService smartService;

    /** 场景模板：固定 6 个场景 + 默认日期（明天） */
    @Operation(summary = "eq_smart-场景模板")
    @GetMapping(value = "/scenes")
    public Result<Map<String, Object>> scenes() {
        return smartService.scenes();
    }

    /** 智配方案：按场景/日期/时段/人数匹配设备与场地 */
    @Operation(summary = "eq_smart-智配方案")
    @GetMapping(value = "/match")
    public Result<Map<String, Object>> match(@RequestParam(name = "scene", required = false) String scene,
                                             @RequestParam(name = "date", required = false) String date,
                                             @RequestParam(name = "start", required = false) String start,
                                             @RequestParam(name = "end", required = false) String end,
                                             @RequestParam(name = "people", required = false) Integer people) {
        return smartService.match(scene, date, start, end, people);
    }
}
