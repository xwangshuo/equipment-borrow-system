package org.jeecg.modules.eqconsumable.controller;

import java.util.Arrays;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jeecg.common.api.vo.Result;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqconsumable.entity.EqConsumable;
import org.jeecg.modules.eqconsumable.mapper.EqConsumableMapper;
import org.jeecg.modules.eqconsumable.service.IEqConsumableService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

/**
 * @Description: 耗材台账
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_consumable")
@RestController
@RequestMapping("/eqconsumable/eqConsumable")
@Slf4j
public class EqConsumableController extends JeecgController<EqConsumable, IEqConsumableService> {

    @Autowired
    private IEqConsumableService eqConsumableService;
    @Autowired
    private EqConsumableMapper consumableMapper;

    @Operation(summary = "eq_consumable-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqConsumable>> queryPageList(EqConsumable eqConsumable,
                                                     @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                     @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                     HttpServletRequest req) {
        String codeKeyword = eqConsumable.getConsumableCode();
        String nameKeyword = eqConsumable.getConsumableName();
        eqConsumable.setConsumableCode(null);
        eqConsumable.setConsumableName(null);
        QueryWrapper<EqConsumable> queryWrapper = QueryGenerator.initQueryWrapper(eqConsumable, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(codeKeyword)) {
            queryWrapper.like("consumable_code", codeKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("consumable_name", nameKeyword.trim());
        }
        queryWrapper.orderByAsc("category", "consumable_code");
        Page<EqConsumable> page = new Page<EqConsumable>(pageNo, pageSize);
        IPage<EqConsumable> pageList = eqConsumableService.page(page, queryWrapper);
        for (EqConsumable item : pageList.getRecords()) {
            item.setLowStock(item.getAvailableNum() != null && item.getWarnThreshold() != null
                    && item.getAvailableNum() <= item.getWarnThreshold());
        }
        return Result.OK(pageList);
    }

    /** 领用页下拉：正常状态且有库存 */
    @Operation(summary = "eq_consumable-可领用耗材列表")
    @GetMapping(value = "/availableList")
    public Result<List<EqConsumable>> availableList() {
        QueryWrapper<EqConsumable> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "1").gt("available_num", 0).orderByAsc("consumable_name");
        return Result.OK(eqConsumableService.list(wrapper));
    }

    @Operation(summary = "eq_consumable-低库存预警")
    @GetMapping(value = "/lowStock")
    public Result<List<EqConsumable>> lowStock() {
        return Result.OK(eqConsumableService.listLowStock());
    }

    @AutoLog(value = "eq_consumable-添加耗材")
    @Operation(summary = "eq_consumable-添加")
    @RequiresPermissions("eqconsumable:eq_consumable:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqConsumable eqConsumable) {
        if (eqConsumable == null) {
            return Result.error("耗材信息不能为空");
        }
        if (oConvertUtils.isEmpty(eqConsumable.getConsumableCode())) {
            return Result.error("请填写耗材编号");
        }
        if (oConvertUtils.isEmpty(eqConsumable.getConsumableName())) {
            return Result.error("请填写耗材名称");
        }
        if (eqConsumable.getTotalNum() == null || eqConsumable.getTotalNum() < 0) {
            return Result.error("库存总量不能为负数");
        }
        Long exists = eqConsumableService.count(new QueryWrapper<EqConsumable>()
                .eq("consumable_code", eqConsumable.getConsumableCode().trim()));
        if (exists != null && exists > 0) {
            return Result.error("耗材编号 " + eqConsumable.getConsumableCode().trim() + " 已存在");
        }
        eqConsumable.setId(null);
        eqConsumable.setStatus("2".equals(eqConsumable.getStatus()) ? "2" : "1");
        eqConsumable.setAvailableNum(eqConsumable.getTotalNum());
        eqConsumable.setWarnThreshold(eqConsumable.getWarnThreshold() == null ? 5 : eqConsumable.getWarnThreshold());
        eqConsumable.setCreateBy(null);
        eqConsumable.setCreateTime(null);
        eqConsumable.setUpdateBy(null);
        eqConsumable.setUpdateTime(null);
        eqConsumable.setSysOrgCode(null);
        eqConsumable.setDelFlag(0);
        eqConsumableService.save(eqConsumable);
        return Result.OK("添加成功！");
    }

    @AutoLog(value = "eq_consumable-编辑")
    @Operation(summary = "eq_consumable-编辑")
    @RequiresPermissions("eqconsumable:eq_consumable:edit")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody EqConsumable eqConsumable) {
        if (eqConsumable == null || oConvertUtils.isEmpty(eqConsumable.getId())) {
            return Result.error("缺少耗材ID");
        }
        EqConsumable db = eqConsumableService.getById(eqConsumable.getId());
        if (db == null) {
            return Result.error("耗材不存在或已删除");
        }
        Integer total = eqConsumable.getTotalNum() == null ? db.getTotalNum() : eqConsumable.getTotalNum();
        if (total == null || total < 0) {
            return Result.error("库存总量不能为负数");
        }
        int issued = consumableMapper.sumIssued(db.getId());
        if (total < issued) {
            return Result.error("库存总量不能小于已发放数量 " + issued);
        }
        eqConsumable.setTotalNum(total);
        eqConsumable.setAvailableNum(total - issued);
        eqConsumable.setStatus("2".equals(eqConsumable.getStatus()) ? "2" : (eqConsumable.getStatus() == null ? db.getStatus() : "1"));
        eqConsumable.setCreateBy(db.getCreateBy());
        eqConsumable.setCreateTime(db.getCreateTime());
        eqConsumable.setSysOrgCode(db.getSysOrgCode());
        eqConsumable.setDelFlag(db.getDelFlag());
        eqConsumableService.updateById(eqConsumable);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "eq_consumable-通过id删除")
    @Operation(summary = "eq_consumable-通过id删除")
    @RequiresPermissions("eqconsumable:eq_consumable:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        eqConsumableService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_consumable-批量删除")
    @Operation(summary = "eq_consumable-批量删除")
    @RequiresPermissions("eqconsumable:eq_consumable:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        eqConsumableService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_consumable-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqConsumable> queryById(@RequestParam(name = "id", required = true) String id) {
        EqConsumable eqConsumable = eqConsumableService.getById(id);
        if (eqConsumable == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(eqConsumable);
    }

    @RequiresPermissions("eqconsumable:eq_consumable:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqConsumable eqConsumable) {
        return super.exportXls(request, eqConsumable, EqConsumable.class, "eq_consumable");
    }

    @RequiresPermissions("eqconsumable:eq_consumable:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqConsumable.class);
    }

    @Override
    protected void beforeImport(List<EqConsumable> list) {
        if (list == null) {
            return;
        }
        int row = 0;
        for (EqConsumable item : list) {
            row++;
            if (oConvertUtils.isEmpty(item.getConsumableCode()) || oConvertUtils.isEmpty(item.getConsumableName())) {
                throw new JeecgBootException("第 " + row + " 行缺少耗材编号或耗材名称");
            }
            if (item.getTotalNum() == null || item.getTotalNum() < 0) {
                throw new JeecgBootException("第 " + row + " 行库存总量不能为负数");
            }
            item.setId(null);
            item.setAvailableNum(item.getTotalNum());
            item.setStatus("2".equals(item.getStatus()) ? "2" : "1");
            item.setDelFlag(0);
        }
    }

    private static List<String> splitIds(String ids) {
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }
}
