package org.jeecg.modules.eqconsumerecord.controller;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqconsumable.entity.EqConsumable;
import org.jeecg.modules.eqconsumable.service.IEqConsumableService;
import org.jeecg.modules.eqcommon.constant.EqConsumeStatus;
import org.jeecg.modules.eqconsumerecord.entity.EqConsumeRecord;
import org.jeecg.modules.eqconsumerecord.service.IEqConsumeRecordService;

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
 * @Description: 耗材领用记录
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_consume_record")
@RestController
@RequestMapping("/eqconsume/eqConsumeRecord")
@Slf4j
public class EqConsumeRecordController extends JeecgController<EqConsumeRecord, IEqConsumeRecordService> {

    @Autowired
    private IEqConsumeRecordService eqConsumeRecordService;
    @Autowired
    private IEqConsumableService eqConsumableService;

    private LoginUser currentUser() {
        return (LoginUser) SecurityUtils.getSubject().getPrincipal();
    }

    private boolean canSeeAll() {
        Subject subject = SecurityUtils.getSubject();
        return subject.isPermitted("eqconsume:eq_consume_record:issue")
                || subject.isPermitted("eqconsume:eq_consume_record:manageAll")
                || subject.isPermitted("eqconsume:eq_consume_record:exportXls");
    }

    /** 是否本人提交：优先 applicant_id，历史数据回退 create_by */
    private boolean isOwner(EqConsumeRecord record, LoginUser loginUser) {
        if (record == null || loginUser == null) {
            return false;
        }
        if (record.getApplicantId() != null) {
            return record.getApplicantId().equals(loginUser.getId());
        }
        return record.getCreateBy() != null && record.getCreateBy().equals(loginUser.getUsername());
    }

    /** 删除归属：manageAll 可删全部，其他人只能删本人的单 */
    private boolean canDelete(EqConsumeRecord record) {
        return SecurityUtils.getSubject().isPermitted("eqconsume:eq_consume_record:manageAll")
                || isOwner(record, currentUser());
    }

    @Operation(summary = "eq_consume_record-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqConsumeRecord>> queryPageList(EqConsumeRecord eqConsumeRecord,
                                                        @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                        @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                        HttpServletRequest req) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String noKeyword = eqConsumeRecord.getRecordNo();
        String nameKeyword = eqConsumeRecord.getConsumableName();
        String applicantKeyword = eqConsumeRecord.getApplicantName();
        eqConsumeRecord.setRecordNo(null);
        eqConsumeRecord.setConsumableName(null);
        eqConsumeRecord.setApplicantName(null);
        QueryWrapper<EqConsumeRecord> queryWrapper = QueryGenerator.initQueryWrapper(eqConsumeRecord, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(noKeyword)) {
            queryWrapper.like("record_no", noKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("consumable_name", nameKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(applicantKeyword)) {
            queryWrapper.like("applicant_name", applicantKeyword.trim());
        }
        if (!canSeeAll()) {
            String username = loginUser.getUsername();
            String userId = loginUser.getId();
            queryWrapper.and(w -> w.eq("create_by", username).or().eq("applicant_id", userId));
        }
        queryWrapper.orderByDesc("create_time");
        Page<EqConsumeRecord> page = new Page<EqConsumeRecord>(pageNo, pageSize);
        IPage<EqConsumeRecord> pageList = eqConsumeRecordService.page(page, queryWrapper);
        for (EqConsumeRecord record : pageList.getRecords()) {
            EqConsumable consumable = record.getConsumableId() == null ? null : eqConsumableService.getById(record.getConsumableId());
            if (consumable != null) {
                record.setUnit(consumable.getUnit());
                record.setStockLeft(consumable.getAvailableNum());
            }
        }
        return Result.OK(pageList);
    }

    @Operation(summary = "eq_consume_record-状态计数")
    @GetMapping(value = "/statusCount")
    public Result<Map<String, Integer>> statusCount() {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String createBy = canSeeAll() ? null : loginUser.getUsername();
        String applicantId = canSeeAll() ? null : loginUser.getId();
        return Result.OK(eqConsumeRecordService.statusCount(createBy, applicantId));
    }

    @AutoLog(value = "eq_consume_record-提交领用")
    @Operation(summary = "eq_consume_record-提交领用")
    @RequiresPermissions("eqconsume:eq_consume_record:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqConsumeRecord eqConsumeRecord) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        eqConsumeRecordService.submit(eqConsumeRecord, loginUser);
        return Result.OK("领用申请已提交，等待发放");
    }

    @AutoLog(value = "eq_consume_record-发放")
    @Operation(summary = "eq_consume_record-发放")
    @RequiresPermissions("eqconsume:eq_consume_record:issue")
    @PostMapping(value = "/issue")
    public Result<String> issue(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少领用单ID");
        }
        eqConsumeRecordService.issue(id, loginUser);
        return Result.OK("已发放，库存已扣减");
    }

    @AutoLog(value = "eq_consume_record-驳回")
    @Operation(summary = "eq_consume_record-驳回")
    @RequiresPermissions("eqconsume:eq_consume_record:reject")
    @PostMapping(value = "/reject")
    public Result<String> reject(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少领用单ID");
        }
        eqConsumeRecordService.reject(id, paramRemark(params), loginUser);
        return Result.OK("已驳回");
    }

    @AutoLog(value = "eq_consume_record-退回")
    @Operation(summary = "eq_consume_record-退回")
    @RequiresPermissions("eqconsume:eq_consume_record:returnBack")
    @PostMapping(value = "/returnBack")
    public Result<String> returnBack(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少领用单ID");
        }
        eqConsumeRecordService.returnBack(id, loginUser);
        return Result.OK("已退回，库存已回补");
    }

    @AutoLog(value = "eq_consume_record-通过id删除")
    @Operation(summary = "eq_consume_record-通过id删除")
    @RequiresPermissions("eqconsume:eq_consume_record:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        EqConsumeRecord record = eqConsumeRecordService.getById(id);
        if (record == null) {
            return Result.error("领用单不存在");
        }
        if (!EqConsumeStatus.REJECTED.equals(record.getStatus())
                && !EqConsumeStatus.RETURNED.equals(record.getStatus())) {
            return Result.error("只能删除已驳回或已退回的领用单");
        }
        if (!canDelete(record)) {
            return Result.error("只能删除本人提交的领用单");
        }
        eqConsumeRecordService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_consume_record-批量删除")
    @Operation(summary = "eq_consume_record-批量删除")
    @RequiresPermissions("eqconsume:eq_consume_record:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        for (String id : idList) {
            EqConsumeRecord record = eqConsumeRecordService.getById(id);
            if (record != null && !EqConsumeStatus.REJECTED.equals(record.getStatus())
                    && !EqConsumeStatus.RETURNED.equals(record.getStatus())) {
                return Result.error("存在未结束的领用单，不能批量删除（" + record.getRecordNo() + "）");
            }
            if (record != null && !canDelete(record)) {
                return Result.error("只能删除本人提交的领用单（" + record.getRecordNo() + "）");
            }
        }
        eqConsumeRecordService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_consume_record-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqConsumeRecord> queryById(@RequestParam(name = "id", required = true) String id) {
        EqConsumeRecord eqConsumeRecord = eqConsumeRecordService.getById(id);
        if (eqConsumeRecord == null) {
            return Result.error("未找到对应数据");
        }
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        if (!canSeeAll() && !isOwner(eqConsumeRecord, loginUser)) {
            return Result.error("无权查看该领用单");
        }
        return Result.OK(eqConsumeRecord);
    }

    @RequiresPermissions("eqconsume:eq_consume_record:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqConsumeRecord eqConsumeRecord) {
        return super.exportXls(request, eqConsumeRecord, EqConsumeRecord.class, "eq_consume_record");
    }

    @RequiresPermissions("eqconsume:eq_consume_record:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqConsumeRecord.class);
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
