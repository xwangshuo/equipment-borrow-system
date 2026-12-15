package org.jeecg.modules.eqstocktake.controller;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqcommon.scope.EqDataScope;
import org.jeecg.modules.eqstocktake.entity.EqStocktake;
import org.jeecg.modules.eqstocktake.entity.EqStocktakeItem;
import org.jeecg.modules.eqstocktake.service.IEqStocktakeService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

/**
 * @Description: 资产盘点
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_stocktake")
@RestController
@RequestMapping("/eqstocktake/eqStocktake")
@Slf4j
public class EqStocktakeController extends JeecgController<EqStocktake, IEqStocktakeService> {

    @Autowired
    private IEqStocktakeService eqStocktakeService;

    @Operation(summary = "eq_stocktake-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqStocktake>> queryPageList(EqStocktake eqStocktake,
                                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                    HttpServletRequest req) {
        String nameKeyword = eqStocktake.getStocktakeName();
        eqStocktake.setStocktakeName(null);
        QueryWrapper<EqStocktake> queryWrapper = QueryGenerator.initQueryWrapper(eqStocktake, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("stocktake_name", nameKeyword.trim());
        }
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
        boolean all = EqDataScope.isAll(subject, "eq_asset_manager", "eq_auditor", "eq_statistician");
        boolean dept = subject.hasRole("eq_keeper") || subject.hasRole("eq_lab_manager");
        EqDataScope.restrict(queryWrapper, loginUser, all, dept);
        queryWrapper.orderByDesc("create_time");
        Page<EqStocktake> page = new Page<EqStocktake>(pageNo, pageSize);
        IPage<EqStocktake> pageList = eqStocktakeService.page(page, queryWrapper);
        for (EqStocktake task : pageList.getRecords()) {
            task.setCheckedCount(eqStocktakeService.countChecked(task.getId()));
        }
        return Result.OK(pageList);
    }

    @Operation(summary = "eq_stocktake-盘点明细")
    @GetMapping(value = "/itemList")
    public Result<List<EqStocktakeItem>> itemList(@RequestParam(name = "stocktakeId", required = true) String stocktakeId) {
        return Result.OK(eqStocktakeService.listItems(stocktakeId));
    }

    @AutoLog(value = "eq_stocktake-创建盘点")
    @Operation(summary = "eq_stocktake-创建盘点")
    @RequiresPermissions("eqstocktake:eq_stocktake:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqStocktake eqStocktake) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        eqStocktakeService.createTask(eqStocktake, loginUser);
        return Result.OK("盘点任务已创建，共 " + eqStocktake.getTotalCount() + " 项资产待盘");
    }

    @AutoLog(value = "eq_stocktake-录入实盘")
    @Operation(summary = "eq_stocktake-录入实盘")
    @RequiresPermissions("eqstocktake:eq_stocktake:record")
    @PostMapping(value = "/record")
    public Result<String> record(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String itemId = params == null || params.get("itemId") == null ? null : String.valueOf(params.get("itemId"));
        if (itemId == null || itemId.isEmpty()) {
            return Result.error("缺少盘点明细ID");
        }
        Object actual = params.get("actualNum");
        if (actual == null || String.valueOf(actual).trim().isEmpty()) {
            return Result.error("请填写实盘数量");
        }
        Integer actualNum;
        try {
            actualNum = Integer.parseInt(String.valueOf(actual).trim());
        } catch (NumberFormatException e) {
            return Result.error("实盘数量必须是整数");
        }
        String remark = params.get("remark") == null ? null : String.valueOf(params.get("remark"));
        eqStocktakeService.recordItem(itemId, actualNum, remark, loginUser);
        return Result.OK("已保存实盘数量");
    }

    @AutoLog(value = "eq_stocktake-完成盘点")
    @Operation(summary = "eq_stocktake-完成盘点")
    @RequiresPermissions("eqstocktake:eq_stocktake:finish")
    @PostMapping(value = "/finish")
    public Result<String> finish(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = params == null || params.get("id") == null ? null : String.valueOf(params.get("id"));
        if (id == null || id.isEmpty()) {
            return Result.error("缺少盘点任务ID");
        }
        eqStocktakeService.finish(id, loginUser);
        return Result.OK("盘点已完成，差异已同步到资产台账");
    }

    @AutoLog(value = "eq_stocktake-通过id删除")
    @Operation(summary = "eq_stocktake-通过id删除")
    @RequiresPermissions("eqstocktake:eq_stocktake:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        EqStocktake task = eqStocktakeService.getById(id);
        if (task == null) {
            return Result.error("盘点任务不存在");
        }
        if ("1".equals(task.getStatus())) {
            return Result.error("已完成的盘点任务不能删除");
        }
        eqStocktakeService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_stocktake-批量删除")
    @Operation(summary = "eq_stocktake-批量删除")
    @RequiresPermissions("eqstocktake:eq_stocktake:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        for (String id : idList) {
            EqStocktake task = eqStocktakeService.getById(id);
            if (task != null && "1".equals(task.getStatus())) {
                return Result.error("已完成的盘点任务不能删除（" + task.getStocktakeNo() + "）");
            }
        }
        eqStocktakeService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_stocktake-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqStocktake> queryById(@RequestParam(name = "id", required = true) String id) {
        EqStocktake eqStocktake = eqStocktakeService.getById(id);
        if (eqStocktake == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(eqStocktake);
    }

    @RequiresPermissions("eqstocktake:eq_stocktake:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqStocktake eqStocktake) {
        EqDataScope.assertAll(SecurityUtils.getSubject(),
                "eq_asset_manager", "eq_auditor", "eq_statistician");
        return super.exportXls(request, eqStocktake, EqStocktake.class, "eq_stocktake");
    }

    @RequiresPermissions("eqstocktake:eq_stocktake:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqStocktake.class);
    }

    private static List<String> splitIds(String ids) {
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }
}
