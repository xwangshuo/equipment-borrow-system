package org.jeecg.modules.eqbooking.controller;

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
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqbooking.service.IEqBookingService;
import org.jeecg.modules.eqkernel.service.EqIdempotencyService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;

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
 * @Description: 场地预约
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_booking")
@RestController
@RequestMapping("/eqbooking/eqBooking")
@Slf4j
public class EqBookingController extends JeecgController<EqBooking, IEqBookingService> {

    @Autowired
    private IEqBookingService eqBookingService;
    @Autowired
    private EqIdempotencyService idempotencyService;
    @Autowired
    private ObjectMapper objectMapper;

    private LoginUser currentUser() {
        return (LoginUser) SecurityUtils.getSubject().getPrincipal();
    }

    /** 审核角色、经办角色、导出角色看全量，其余只看本人预约 */
    private boolean canSeeAll() {
        Subject subject = SecurityUtils.getSubject();
        return subject.isPermitted("eqbooking:eq_booking:approve")
                || subject.isPermitted("eqbooking:eq_booking:manageAll")
                || subject.isPermitted("eqbooking:eq_booking:exportXls");
    }

    @Operation(summary = "eq_booking-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqBooking>> queryPageList(EqBooking eqBooking,
                                                  @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                  @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                  HttpServletRequest req) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String noKeyword = eqBooking.getBookingNo();
        String roomKeyword = eqBooking.getRoomName();
        String applicantKeyword = eqBooking.getApplicantName();
        eqBooking.setBookingNo(null);
        eqBooking.setRoomName(null);
        eqBooking.setApplicantName(null);
        QueryWrapper<EqBooking> queryWrapper = QueryGenerator.initQueryWrapper(eqBooking, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(noKeyword)) {
            queryWrapper.like("booking_no", noKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(roomKeyword)) {
            queryWrapper.like("room_name", roomKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(applicantKeyword)) {
            queryWrapper.like("applicant_name", applicantKeyword.trim());
        }
        if (!canSeeAll()) {
            String username = loginUser.getUsername();
            String userId = loginUser.getId();
            queryWrapper.and(w -> w.eq("create_by", username).or().eq("applicant_id", userId));
        }
        // 按开始时间升序更适合"日程"阅读，列表默认展示最近待办
        queryWrapper.orderByDesc("create_time");
        Page<EqBooking> page = new Page<EqBooking>(pageNo, pageSize);
        IPage<EqBooking> pageList = eqBookingService.page(page, queryWrapper);
        return Result.OK(pageList);
    }

    @Operation(summary = "eq_booking-状态计数")
    @GetMapping(value = "/statusCount")
    public Result<Map<String, Integer>> statusCount() {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String createBy = canSeeAll() ? null : loginUser.getUsername();
        String applicantId = canSeeAll() ? null : loginUser.getId();
        return Result.OK(eqBookingService.statusCount(createBy, applicantId));
    }

    /** 场地日程：返回某场地某天的有效预约，供日历视图使用 */
    @Operation(summary = "eq_booking-场地日程")
    @GetMapping(value = "/dayPlan")
    public Result<List<EqBooking>> dayPlan(@RequestParam(name = "roomId") String roomId,
                                           @RequestParam(name = "date") String date) {
        QueryWrapper<EqBooking> wrapper = new QueryWrapper<>();
        wrapper.eq("room_id", roomId)
                .ge("start_time", date + " 00:00:00")
                .le("start_time", date + " 23:59:59")
                .ne("status", "5")
                .ne("status", "2")
                .orderByAsc("start_time");
        return Result.OK(eqBookingService.list(wrapper));
    }

    @AutoLog(value = "eq_booking-提交预约")
    @Operation(summary = "eq_booking-提交预约")
    @RequiresPermissions("eqbooking:eq_booking:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqBooking eqBooking,
                              @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String key = null;
        String requestHash = null;
        if (idempotencyKey != null && !idempotencyKey.trim().isEmpty()) {
            key = "booking:submit:" + loginUser.getId() + ":" + idempotencyKey.trim();
            try {
                requestHash = EqIdempotencyService.sha256(objectMapper.writeValueAsString(eqBooking));
            } catch (Exception e) {
                return Result.error("请求参数序列化失败，请重试");
            }
        }
        idempotencyService.execute(key, requestHash, () -> {
            EqBooking saved = eqBookingService.submit(eqBooking, loginUser);
            return saved.getId();
        });
        return Result.OK("预约提交成功，等待审核");
    }

    @AutoLog(value = "eq_booking-审核")
    @Operation(summary = "eq_booking-审核")
    @RequiresPermissions("eqbooking:eq_booking:approve")
    @PostMapping(value = "/approve")
    public Result<String> approve(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        Boolean pass = parsePass(params);
        if (pass == null) {
            return Result.error("缺少审核结论参数 pass");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少预约ID");
        }
        eqBookingService.approve(id, pass, paramRemark(params), loginUser);
        return Result.OK(pass ? "审核通过" : "已驳回");
    }

    @AutoLog(value = "eq_booking-签到")
    @Operation(summary = "eq_booking-签到")
    @RequiresPermissions("eqbooking:eq_booking:checkin")
    @PostMapping(value = "/checkin")
    public Result<String> checkin(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少预约ID");
        }
        eqBookingService.checkin(id, loginUser, SecurityUtils.getSubject().isPermitted("eqbooking:eq_booking:manageAll"));
        return Result.OK("签到成功，场地开始使用");
    }

    @AutoLog(value = "eq_booking-结束使用")
    @Operation(summary = "eq_booking-结束使用")
    @RequiresPermissions("eqbooking:eq_booking:finish")
    @PostMapping(value = "/finish")
    public Result<String> finish(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少预约ID");
        }
        eqBookingService.finish(id, loginUser, SecurityUtils.getSubject().isPermitted("eqbooking:eq_booking:manageAll"));
        return Result.OK("已结束使用");
    }

    @AutoLog(value = "eq_booking-取消预约")
    @Operation(summary = "eq_booking-取消预约")
    @RequiresPermissions("eqbooking:eq_booking:cancel")
    @PostMapping(value = "/cancel")
    public Result<String> cancel(@RequestBody Map<String, Object> params) {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            return Result.error("未登录或登录已过期");
        }
        String id = paramId(params);
        if (id == null) {
            return Result.error("缺少预约ID");
        }
        eqBookingService.cancel(id, loginUser, SecurityUtils.getSubject().isPermitted("eqbooking:eq_booking:manageAll"));
        return Result.OK("预约已取消");
    }

    @AutoLog(value = "eq_booking-通过id删除")
    @Operation(summary = "eq_booking-通过id删除")
    @RequiresPermissions("eqbooking:eq_booking:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        EqBooking booking = eqBookingService.getById(id);
        if (booking == null) {
            return Result.error("预约不存在");
        }
        if (!"5".equals(booking.getStatus()) && !"2".equals(booking.getStatus()) && !"6".equals(booking.getStatus())) {
            return Result.error("只能删除已取消、已驳回或已爽约的预约");
        }
        eqBookingService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_booking-批量删除")
    @Operation(summary = "eq_booking-批量删除")
    @RequiresPermissions("eqbooking:eq_booking:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        for (String id : idList) {
            EqBooking booking = eqBookingService.getById(id);
            if (booking != null && !"5".equals(booking.getStatus()) && !"2".equals(booking.getStatus()) && !"6".equals(booking.getStatus())) {
                return Result.error("存在有效预约，不能批量删除（" + booking.getBookingNo() + "）");
            }
        }
        eqBookingService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_booking-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqBooking> queryById(@RequestParam(name = "id", required = true) String id) {
        EqBooking eqBooking = eqBookingService.getById(id);
        if (eqBooking == null) {
            return Result.error("未找到对应数据");
        }
        LoginUser loginUser = currentUser();
        if (loginUser != null && !canSeeAll()) {
            boolean owner = eqBooking.getApplicantId() != null
                    ? eqBooking.getApplicantId().equals(loginUser.getId())
                    : eqBooking.getCreateBy() != null && eqBooking.getCreateBy().equals(loginUser.getUsername());
            if (!owner) {
                return Result.error("无权查看该预约");
            }
        }
        return Result.OK(eqBooking);
    }

    @RequiresPermissions("eqbooking:eq_booking:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqBooking eqBooking) {
        return super.exportXls(request, eqBooking, EqBooking.class, "eq_booking");
    }

    @RequiresPermissions("eqbooking:eq_booking:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqBooking.class);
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
