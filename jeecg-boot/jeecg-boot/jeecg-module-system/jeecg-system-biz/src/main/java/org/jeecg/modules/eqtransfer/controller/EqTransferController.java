package org.jeecg.modules.eqtransfer.controller;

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
import org.jeecg.modules.eqtransfer.entity.EqTransfer;
import org.jeecg.modules.eqtransfer.service.IEqTransferService;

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
 * @Description: 资产调拨
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_transfer")
@RestController
@RequestMapping("/eqtransfer/eqTransfer")
@Slf4j
public class EqTransferController extends JeecgController<EqTransfer, IEqTransferService> {

    @Autowired
    private IEqTransferService eqTransferService;

    @Operation(summary = "eq_transfer-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqTransfer>> queryPageList(EqTransfer eqTransfer,
                                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                   HttpServletRequest req) {
        String noKeyword = eqTransfer.getTransferNo();
        String nameKeyword = eqTransfer.getEquipmentName();
        eqTransfer.setTransferNo(null);
        eqTransfer.setEquipmentName(null);
        QueryWrapper<EqTransfer> queryWrapper = QueryGenerator.initQueryWrapper(eqTransfer, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(noKeyword)) {
            queryWrapper.like("transfer_no", noKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("equipment_name", nameKeyword.trim());
        }
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
        boolean all = EqDataScope.isAll(subject, "eq_asset_manager", "eq_asset_office", "eq_auditor", "eq_statistician");
        boolean dept = subject.hasRole("eq_dept_leader") || subject.hasRole("eq_keeper") || subject.hasRole("eq_lab_manager");
        EqDataScope.restrict(queryWrapper, loginUser, all, dept);
        queryWrapper.orderByDesc("create_time");
        Page<EqTransfer> page = new Page<EqTransfer>(pageNo, pageSize);
        IPage<EqTransfer> pageList = eqTransferService.page(page, queryWrapper);
        return Result.OK(pageList);
    }

    @AutoLog(value = "eq_transfer-提交调拨")
    @Operation(summary = "eq_transfer-提交调拨")
    @RequiresPermissions("eqtransfer:eq_transfer:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqTransfer eqTransfer) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        eqTransferService.submit(eqTransfer, loginUser);
        return Result.OK("调拨申请已提交，等待审批");
    }

    @AutoLog(value = "eq_transfer-审批")
    @Operation(summary = "eq_transfer-审批")
    @RequiresPermissions("eqtransfer:eq_transfer:approve")
    @PostMapping(value = "/approve")
    public Result<String> approve(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        Boolean pass = parsePass(params);
        if (pass == null) {
            return Result.error("缺少审批结论参数 pass");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少调拨单ID");
        }
        eqTransferService.approve(id, pass, paramRemark(params), loginUser);
        return Result.OK(pass ? "审批通过" : "已驳回");
    }

    @AutoLog(value = "eq_transfer-经办完成")
    @Operation(summary = "eq_transfer-经办完成")
    @RequiresPermissions("eqtransfer:eq_transfer:finish")
    @PostMapping(value = "/finish")
    public Result<String> finish(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少调拨单ID");
        }
        eqTransferService.finish(id, loginUser);
        return Result.OK("调拨已完成，设备位置已更新");
    }

    @AutoLog(value = "eq_transfer-通过id删除")
    @Operation(summary = "eq_transfer-通过id删除")
    @RequiresPermissions("eqtransfer:eq_transfer:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        EqTransfer transfer = eqTransferService.getById(id);
        if (transfer == null) {
            return Result.error("调拨单不存在");
        }
        if (!"0".equals(transfer.getStatus()) && !"2".equals(transfer.getStatus())) {
            return Result.error("只能删除待审批或已驳回的调拨单");
        }
        eqTransferService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_transfer-批量删除")
    @Operation(summary = "eq_transfer-批量删除")
    @RequiresPermissions("eqtransfer:eq_transfer:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        for (String id : idList) {
            EqTransfer transfer = eqTransferService.getById(id);
            if (transfer != null && !"0".equals(transfer.getStatus()) && !"2".equals(transfer.getStatus())) {
                return Result.error("存在已通过或已完成的调拨单，不能批量删除（" + transfer.getTransferNo() + "）");
            }
        }
        eqTransferService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_transfer-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqTransfer> queryById(@RequestParam(name = "id", required = true) String id) {
        EqTransfer eqTransfer = eqTransferService.getById(id);
        if (eqTransfer == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(eqTransfer);
    }

    @RequiresPermissions("eqtransfer:eq_transfer:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqTransfer eqTransfer) {
        EqDataScope.assertAll(SecurityUtils.getSubject(),
                "eq_asset_manager", "eq_asset_office", "eq_auditor", "eq_statistician");
        return super.exportXls(request, eqTransfer, EqTransfer.class, "eq_transfer");
    }

    @RequiresPermissions("eqtransfer:eq_transfer:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqTransfer.class);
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
