package org.jeecg.modules.eqatlas.controller;

import java.util.Map;

import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.eqatlas.service.IEqAtlasService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 资源智图 EqAtlas：一屏看清楼栋/房间实时状态、今日排程、室内设备与负载。
 * 登录即可访问，不挂额外权限位（与既有看板接口口径一致）。
 */
@Tag(name = "eq_atlas")
@RestController
@RequestMapping("/eqatlas/eqAtlas")
public class EqAtlasController {

    @Autowired
    private IEqAtlasService atlasService;

    /** 智图总览：汇总指标 + 建筑房间视图 + 未归属设备点位 */
    @Operation(summary = "eq_atlas-资源智图总览")
    @GetMapping(value = "/overview")
    public Result<Map<String, Object>> overview() {
        return Result.OK(atlasService.overview());
    }
}
