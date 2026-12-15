package org.jeecg.modules.eqdisposal.controller;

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
import org.jeecg.modules.eqdisposal.entity.EqDisposal;
import org.jeecg.modules.eqdisposal.service.IEqDisposalService;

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
 * @Description: 资产报废
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_disposal")
@RestController
@RequestMapping("/eqdisposal/eqDisposal")
@Slf4j
public class EqDisposalController extends JeecgController<EqDisposal, IEqDisposalService> {

    @Autowired
    private IEqDisposalService eqDisposalService;

    @Operation(summary = "eq_disposal-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqDisposal>> queryPageList(EqDisposal eqDisposal,
                                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                   HttpServletRequest req) {
        String noKeyword = eqDisposal.getDisposalNo();
        String nameKeyword = eqDisposal.getEquipmentName();
        eqDisposal.setDisposalNo(null);
        eqDisposal.setEquipmentName(null);
        QueryWrapper<EqDisposal> queryWrapper = QueryGenerator.initQueryWrapper(eqDisposal, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(noKeyword)) {
            queryWrapper.like("disposal_no", noKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("equipment_name", nameKeyword.trim());
        }
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
        boolean all = EqDataScope.isAll(subject, "eq_asset_manager", "eq_auditor", "eq_statistician", "eq_technician");
        boolean dept = subject.hasRole("eq_keeper") || subject.hasRole("eq_lab_manager");
        EqDataScope.restrict(queryWrapper, loginUser, all, dept);
        queryWrapper.orderByDesc("create_time");
        Page<EqDisposal> page = new Page<EqDisposal>(pageNo, pageSize);
        IPage<EqDisposal> pageList = eqDisposalService.page(page, queryWrapper);
        return Result.OK(pageList);
    }

    @AutoLog(value = "eq_disposal-提交报废")
    @Operation(summary = "eq_disposal-提交报废")
    @RequiresPermissions("eqdisposal:eq_disposal:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqDisposal eqDisposal) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        eqDisposalService.submit(eqDisposal, loginUser);
        return Result.OK("报废申请已提交，等待技术鉴定");
    }

    @AutoLog(value = "eq_disposal-技术鉴定")
    @Operation(summary = "eq_disposal-技术鉴定")
    @RequiresPermissions("eqdisposal:eq_disposal:appraise")
    @PostMapping(value = "/appraise")
    public Result<String> appraise(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        Boolean pass = parsePass(params);
        if (pass == null) {
            return Result.error("缺少鉴定结论参数 pass");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少报废单ID");
        }
        eqDisposalService.appraise(id, pass, paramRemark(params), loginUser);
        return Result.OK(pass ? "鉴定通过，等待处置" : "已驳回");
    }

    @AutoLog(value = "eq_disposal-处置")
    @Operation(summary = "eq_disposal-处置")
    @RequiresPermissions("eqdisposal:eq_disposal:dispose")
    @PostMapping(value = "/dispose")
    public Result<String> dispose(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少报废单ID");
        }
        eqDisposalService.dispose(id, loginUser);
        return Result.OK("处置完成，设备台账已更新");
    }

    @AutoLog(value = "eq_disposal-通过id删除")
    @Operation(summary = "eq_disposal-通过id删除")
    @RequiresPermissions("eqdisposal:eq_disposal:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        EqDisposal disposal = eqDisposalService.getById(id);
        if (disposal == null) {
            return Result.error("报废单不存在");
        }
        if (!"0".equals(disposal.getStatus()) && !"2".equals(disposal.getStatus())) {
            return Result.error("只能删除待鉴定或已驳回的报废单");
        }
        eqDisposalService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_disposal-批量删除")
    @Operation(summary = "eq_disposal-批量删除")
    @RequiresPermissions("eqdisposal:eq_disposal:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        for (String id : idList) {
            EqDisposal disposal = eqDisposalService.getById(id);
            if (disposal != null && !"0".equals(disposal.getStatus()) && !"2".equals(disposal.getStatus())) {
                return Result.error("存在已批准或已处置的报废单，不能批量删除（" + disposal.getDisposalNo() + "）");
            }
        }
        eqDisposalService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_disposal-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqDisposal> queryById(@RequestParam(name = "id", required = true) String id) {
        EqDisposal eqDisposal = eqDisposalService.getById(id);
        if (eqDisposal == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(eqDisposal);
    }

    @RequiresPermissions("eqdisposal:eq_disposal:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqDisposal eqDisposal) {
        EqDataScope.assertAll(SecurityUtils.getSubject(),
                "eq_asset_manager", "eq_auditor", "eq_statistician", "eq_technician");
        return super.exportXls(request, eqDisposal, EqDisposal.class, "eq_disposal");
    }

    @RequiresPermissions("eqdisposal:eq_disposal:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqDisposal.class);
    }

    private Boolean parsePass(Map<String, Object> params) {
        Object passObj = params == null ? null : params.get("pass");
        if (passObj == null || String.valueOf(passObj).trim().isEmpty()) {
            return null;
        }
        String value = String.valueOf(passObj).trim();
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private String paramId(Map<String, Object> params) {
        Object id = params == null ? null : params.get("id");
        return id == null || String.valueOf(id).isEmpty() ? null : String.valueOf(id);
    }

    private String paramRemark(Map<String, Object> params) {
        return params == null || params.get("remark") == null ? "" : String.valueOf(params.get("remark"));
    }

    private static List<String> splitIds(String ids) {
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }
}
