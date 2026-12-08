package org.jeecg.modules.eqboard.controller;

import java.util.HashMap;
import java.util.Map;

import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.eqboard.mapper.EqBoardMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * @Description: 实验室资源运营看板
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_board")
@RestController
@RequestMapping("/eqboard/eqBoard")
public class EqBoardController {

    @Autowired
    private EqBoardMapper boardMapper;

    /** 看板全量数据：一次请求返回概览、分布与趋势，减少页面轮询 */
    @Operation(summary = "eq_board-看板数据")
    @GetMapping(value = "/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> data = new HashMap<>();
        data.put("summary", boardMapper.summary());
        data.put("equipmentStatus", boardMapper.equipmentStatus());
        data.put("applyTrend", boardMapper.applyTrend());
        data.put("roomTop", boardMapper.roomTop());
        data.put("repairCost", boardMapper.repairCost());
        data.put("consumableTop", boardMapper.consumableTop());
        data.put("applyStatus", boardMapper.applyStatus());
        data.put("bookingStatus", boardMapper.bookingStatus());
        data.put("deptDistribution", boardMapper.deptDistribution());
        return Result.OK(data);
    }
}
