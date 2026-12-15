package org.jeecg.modules.eqapply.controller;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqapply.entity.EqApply;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqcommon.constant.EqApplyStatus;
import org.jeecg.modules.eqkernel.service.EqIdempotencyService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.apache.shiro.authz.annotation.RequiresPermissions;

/**
 * @Description: eq_apply
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V2.0
 */
@Tag(name="eq_apply")
@RestController
@RequestMapping("/eqapply/eqApply")
@Slf4j
public class EqApplyController extends JeecgController<EqApply, IEqApplyService> {
	@Autowired
	private IEqApplyService eqApplyService;
	@Autowired
	private EqIdempotencyService idempotencyService;
	@Autowired
	private ObjectMapper objectMapper;

	/**
	 * 数据范围三档：
	 * ALL  全校——设备管理员/设备处/校领导、审计与统计导出；
	 * DEPT 本院系——院系负责人二级审批、指导教师一级审批、保管员/实验室负责人借还经办；
	 * SELF 仅本人——普通借用人。
	 * 本院系按 org_code 前两级（6 位）近似，精确到实验室/导师需要给设备补归属字段，列入已知限制。
	 */
	private static final int SCOPE_ALL = 0;
	private static final int SCOPE_DEPT = 1;
	private static final int SCOPE_SELF = 2;
	private static final int DEPT_PREFIX_LENGTH = 6;

	private LoginUser currentUser() {
		return (LoginUser) SecurityUtils.getSubject().getPrincipal();
	}

	private int dataScope() {
		Subject subject = SecurityUtils.getSubject();
		// 全校口径只认“角色 + 明确的全量权限”，不认 exportXls：
		// 否则一次导出权限误配就会把列表/统计/导出全部放大到全校。
		if (subject.hasRole("admin")
				|| subject.hasRole("eq_asset_manager")
				|| subject.hasRole("eq_auditor")
				|| subject.hasRole("eq_statistician")) {
			return SCOPE_ALL;
		}
		if (subject.isPermitted("eqapply:eq_apply:manageAll")
				|| subject.isPermitted("eqapply:eq_apply:approveSpecial")) {
			return SCOPE_ALL;
		}
		// 二级审批同时存在于院系负责人和设备处：设备处看全校，院系负责人只看本院系
		if (subject.isPermitted("eqapply:eq_apply:approve2")) {
			return subject.hasRole("eq_asset_office") ? SCOPE_ALL : SCOPE_DEPT;
		}
		if (subject.isPermitted("eqapply:eq_apply:approve")
				|| subject.isPermitted("eqapply:eq_apply:remark")
				|| subject.isPermitted("eqapply:eq_apply:lend")
				|| subject.isPermitted("eqapply:eq_apply:returnBack")) {
			return SCOPE_DEPT;
		}
		return SCOPE_SELF;
	}

	/** 本院系编码前缀：org_code 每 3 位一级，取前 6 位即学院/校级部门；不足 6 位按原值 */
	private String deptPrefix() {
		LoginUser user = currentUser();
		String org = user == null ? null : user.getOrgCode();
		if (org == null || org.isEmpty()) {
			return null;
		}
		return org.length() <= DEPT_PREFIX_LENGTH ? org : org.substring(0, DEPT_PREFIX_LENGTH);
	}

	/** 申请单是否落在登录人所在院系 */
	private boolean inDept(EqApply apply) {
		String prefix = deptPrefix();
		return prefix != null && apply.getSysOrgCode() != null && apply.getSysOrgCode().startsWith(prefix);
	}

	/**
	 * 分页列表查询
	 */
	@Operation(summary="eq_apply-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<EqApply>> queryPageList(EqApply eqApply,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		// 单号/申请人/设备名按关键字模糊查，避免精确匹配只能整串输入
		String applyNoKeyword = eqApply.getApplyNo();
		String applicantKeyword = eqApply.getApplicantName();
		String equipmentKeyword = eqApply.getEquipmentName();
		eqApply.setApplyNo(null);
		eqApply.setApplicantName(null);
		eqApply.setEquipmentName(null);
		QueryWrapper<EqApply> queryWrapper = QueryGenerator.initQueryWrapper(eqApply, req.getParameterMap());
		if (oConvertUtils.isNotEmpty(applyNoKeyword)) {
			queryWrapper.like("apply_no", applyNoKeyword.trim());
		}
		if (oConvertUtils.isNotEmpty(applicantKeyword)) {
			queryWrapper.like("applicant_name", applicantKeyword.trim());
		}
		if (oConvertUtils.isNotEmpty(equipmentKeyword)) {
			queryWrapper.like("equipment_name", equipmentKeyword.trim());
		}
		int scope = dataScope();
		String username = loginUser.getUsername();
		String userId = loginUser.getId();
		if (scope == SCOPE_SELF) {
			// 与详情 isOwner 口径一致：本人提交（create_by）或本人为申请人（applicant_id）
			queryWrapper.and(w -> w.eq("create_by", username).or().eq("applicant_id", userId));
		} else if (scope == SCOPE_DEPT) {
			String prefix = deptPrefix();
			if (prefix == null) {
				queryWrapper.and(w -> w.eq("create_by", username).or().eq("applicant_id", userId));
			} else {
				// 本院系（含下级实验室）的申请；本人提交的单即使 org_code 为空也始终可见
				queryWrapper.and(w -> w.likeRight("sys_org_code", prefix)
						.or().eq("create_by", username).or().eq("applicant_id", userId));
			}
		}
		queryWrapper.orderByDesc("create_time");
		Page<EqApply> page = new Page<EqApply>(pageNo, pageSize);
		IPage<EqApply> pageList = eqApplyService.page(page, queryWrapper);
		return Result.OK(pageList);
	}

	/**
	 * 状态胶囊计数：一次返回 8 种状态的数量，口径与列表数据范围一致
	 */
	@Operation(summary="eq_apply-状态计数")
	@GetMapping(value = "/statusCount")
	public Result<Map<String, Integer>> statusCount() {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		int scope = dataScope();
		String createBy = scope == SCOPE_ALL ? null : loginUser.getUsername();
		String applicantId = scope == SCOPE_ALL ? null : loginUser.getId();
		String orgPrefix = scope == SCOPE_DEPT ? deptPrefix() : (scope == SCOPE_ALL ? null : "");
		return Result.OK(eqApplyService.statusCount(createBy, applicantId, orgPrefix));
	}

	/**
	 * 即将到期：默认查 24 小时内到期的已借出单，供首页预警栏使用；
	 * 数据范围与列表一致，非全量账号只看本人的单。
	 */
	@Operation(summary="eq_apply-即将到期")
	@GetMapping(value = "/dueSoon")
	public Result<List<EqApply>> dueSoon(
			@RequestParam(name="hours", defaultValue="24") Integer hours,
			@RequestParam(name="limit", defaultValue="5") Integer limit) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		int scope = dataScope();
		String createBy = scope == SCOPE_ALL ? null : loginUser.getUsername();
		String applicantId = scope == SCOPE_ALL ? null : loginUser.getId();
		String orgPrefix = scope == SCOPE_DEPT ? deptPrefix() : (scope == SCOPE_ALL ? null : "");
		return Result.OK(eqApplyService.listDueSoon(hours == null ? 24 : hours, limit == null ? 5 : limit,
				createBy, applicantId, orgPrefix));
	}

	/**
	 *   添加
	 */
	@AutoLog(value = "eq_apply-提交申请")
	@Operation(summary="eq_apply-提交申请")
	@RequiresPermissions("eqapply:eq_apply:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody EqApply eqApply,
							  @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		String key = null;
		String requestHash = null;
		if (idempotencyKey != null && !idempotencyKey.trim().isEmpty()) {
			key = "apply:submit:" + loginUser.getId() + ":" + idempotencyKey.trim();
			try {
				requestHash = EqIdempotencyService.sha256(objectMapper.writeValueAsString(eqApply));
			} catch (Exception e) {
				return Result.error("请求参数序列化失败，请重试");
			}
		}
		idempotencyService.execute(key, requestHash, () -> {
			EqApply saved = eqApplyService.submit(eqApply, loginUser);
			return saved.getId();
		});
		return Result.OK("申请提交成功，等待审批");
	}

	/**
	 * 一级审批（教师 / 实验室主任）
	 */
	@AutoLog(value = "eq_apply-一级审批")
	@Operation(summary="eq_apply-一级审批")
	@RequiresPermissions("eqapply:eq_apply:approve")
	@PostMapping(value = "/approve")
	public Result<String> approve(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		Boolean pass = parsePass(params);
		if (pass == null) {
			return Result.error("缺少审批结论参数 pass");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		eqApplyService.approve(id, pass, paramRemark(params), loginUser, false, false);
		return Result.OK(pass ? "审批通过" : "已驳回");
	}

	/**
	 * 二级审批（院系负责人 / 设备处）
	 */
	@AutoLog(value = "eq_apply-二级审批")
	@Operation(summary="eq_apply-二级审批")
	@RequiresPermissions("eqapply:eq_apply:approve2")
	@PostMapping(value = "/approve2")
	public Result<String> approve2(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		Boolean pass = parsePass(params);
		if (pass == null) {
			return Result.error("缺少审批结论参数 pass");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		eqApplyService.approve(id, pass, paramRemark(params), loginUser, true, false);
		return Result.OK(pass ? "二级审批通过" : "已驳回");
	}

	/**
	 * 特批（分管校领导）
	 */
	@AutoLog(value = "eq_apply-特批")
	@Operation(summary="eq_apply-特批")
	@RequiresPermissions("eqapply:eq_apply:approveSpecial")
	@PostMapping(value = "/approveSpecial")
	public Result<String> approveSpecial(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		Boolean pass = parsePass(params);
		if (pass == null) {
			return Result.error("缺少审批结论参数 pass");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		eqApplyService.approve(id, pass, paramRemark(params), loginUser, true, true);
		return Result.OK(pass ? "特批通过" : "已驳回");
	}

	/**
	 * 代录审批意见（审批秘书，不改变状态）
	 */
	@AutoLog(value = "eq_apply-代录意见")
	@Operation(summary="eq_apply-代录意见")
	@RequiresPermissions("eqapply:eq_apply:remark")
	@PostMapping(value = "/remark")
	public Result<String> remark(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		eqApplyService.recordRemark(id, paramRemark(params), loginUser);
		return Result.OK("意见已代录");
	}

	/**
	 * 登记借出
	 */
	@AutoLog(value = "eq_apply-登记借出")
	@Operation(summary="eq_apply-登记借出")
	@RequiresPermissions("eqapply:eq_apply:lend")
	@PostMapping(value = "/lend")
	public Result<String> lend(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		eqApplyService.lend(id, loginUser);
		return Result.OK("已登记借出");
	}

	/**
	 * 登记归还
	 */
	@AutoLog(value = "eq_apply-登记归还")
	@Operation(summary="eq_apply-登记归还")
	@RequiresPermissions("eqapply:eq_apply:returnBack")
	@PostMapping(value = "/returnBack")
	public Result<String> returnBack(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		String damage = params.get("damageDesc") == null ? null : String.valueOf(params.get("damageDesc"));
		eqApplyService.returnBack(id, damage, loginUser);
		return Result.OK("归还登记完成");
	}

	/**
	 * 申请人取消
	 */
	@AutoLog(value = "eq_apply-取消申请")
	@Operation(summary="eq_apply-取消申请")
	@RequiresPermissions("eqapply:eq_apply:cancel")
	@PostMapping(value = "/cancel")
	public Result<String> cancel(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		eqApplyService.cancel(id, loginUser);
		return Result.OK("申请已取消");
	}

	/**
	 * 续借
	 */
	@AutoLog(value = "eq_apply-续借")
	@Operation(summary="eq_apply-续借")
	@RequiresPermissions("eqapply:eq_apply:renew")
	@PostMapping(value = "/renew")
	public Result<String> renew(@RequestBody Map<String, Object> params) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		String id = paramId(params);
		if (id == null) {
			return Result.error("缺少申请ID");
		}
		if (params.get("endTime") == null) {
			return Result.error("请选择新的结束时间");
		}
		String end = String.valueOf(params.get("endTime"));
		Date newEnd;
		try {
			newEnd = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(end);
		} catch (Exception e) {
			return Result.error("结束时间格式应为 yyyy-MM-dd HH:mm:ss");
		}
		eqApplyService.renew(id, newEnd, loginUser);
		return Result.OK("续借成功");
	}
	
	/**
	 *  编辑：业务校验、归属校验、二级审批阶段限制统一在 service 内完成
	 */
	@AutoLog(value = "eq_apply-编辑")
	@Operation(summary="eq_apply-编辑")
	@RequiresPermissions("eqapply:eq_apply:edit")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody EqApply eqApply) {
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		if (eqApply == null || oConvertUtils.isEmpty(eqApply.getId())) {
			return Result.error("缺少申请ID");
		}
		boolean canManageAll = SecurityUtils.getSubject().isPermitted("eqapply:eq_apply:manageAll");
		eqApplyService.edit(eqApply, loginUser, canManageAll);
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除
	 */
	@AutoLog(value = "eq_apply-通过id删除")
	@Operation(summary="eq_apply-通过id删除")
	@RequiresPermissions("eqapply:eq_apply:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		EqApply apply = eqApplyService.getById(id);
		if (apply == null) {
			return Result.error("申请单不存在");
		}
		if (!EqApplyStatus.PENDING.equals(apply.getStatus())
				&& !EqApplyStatus.REJECTED.equals(apply.getStatus())
				&& !EqApplyStatus.CANCELED.equals(apply.getStatus())) {
			return Result.error("只能删除待审批、已驳回或已取消的申请");
		}
		if (!canDelete(apply)) {
			return Result.error("只能删除本人提交的申请");
		}
		eqApplyService.removeById(id);
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除
	 */
	@AutoLog(value = "eq_apply-批量删除")
	@Operation(summary="eq_apply-批量删除")
	@RequiresPermissions("eqapply:eq_apply:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		List<String> idList = splitIds(ids);
		if (idList.isEmpty()) {
			return Result.error("缺少有效ID");
		}
		List<EqApply> applyList = eqApplyService.listByIds(idList);
		for (EqApply apply : applyList) {
			if (!EqApplyStatus.PENDING.equals(apply.getStatus())
					&& !EqApplyStatus.REJECTED.equals(apply.getStatus())
					&& !EqApplyStatus.CANCELED.equals(apply.getStatus())) {
				return Result.error("存在已通过、已借出或已归还的申请，不能批量删除");
			}
			if (!canDelete(apply)) {
				return Result.error("只能删除本人提交的申请（" + apply.getApplyNo() + "）");
			}
		}
		this.eqApplyService.removeByIds(idList);
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 */
	@Operation(summary="eq_apply-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<EqApply> queryById(@RequestParam(name="id",required=true) String id) {
		EqApply eqApply = eqApplyService.getById(id);
		if(eqApply==null) {
			return Result.error("未找到对应数据");
		}
		LoginUser loginUser = currentUser();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		int scope = dataScope();
		boolean allowed = scope == SCOPE_ALL
				|| isOwner(eqApply, loginUser)
				|| (scope == SCOPE_DEPT && inDept(eqApply));
		if (!allowed) {
			return Result.error("无权查看该申请");
		}
		return Result.OK(eqApply);
	}

    /**
    * 导出excel：只允许全校范围账号导出，避免 exportXls 权限误配直接把全校申请单拿走
    */
    @RequiresPermissions("eqapply:eq_apply:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqApply eqApply) {
        if (dataScope() != SCOPE_ALL) {
            throw new JeecgBootException("当前账号没有全校数据权限，不能导出全量申请单");
        }
        return super.exportXls(request, eqApply, EqApply.class, "eq_apply");
    }

    /**
      * 通过excel导入数据
    */
    @RequiresPermissions("eqapply:eq_apply:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqApply.class);
    }

	/**
	 * 导入前处理：本系统的申请单必须经审批流程产生，导入只允许落“待审批”状态，
	 * 申请人取当前登录人，审批人/单号等受控字段由服务端重写。
	 */
	@Override
	protected void beforeImport(List<EqApply> list) {
		eqApplyService.prepareImport(list, currentUser());
	}

	/** 是否本人提交：优先 applicant_id，历史数据回退 create_by */
	private boolean isOwner(EqApply apply, LoginUser loginUser) {
		if (apply == null || loginUser == null) {
			return false;
		}
		if (apply.getApplicantId() != null) {
			return apply.getApplicantId().equals(loginUser.getId());
		}
		return apply.getCreateBy() != null && apply.getCreateBy().equals(loginUser.getUsername());
	}

	/** 删除归属：manageAll 可删全部，其他人只能删本人的单 */
	private boolean canDelete(EqApply apply) {
		return SecurityUtils.getSubject().isPermitted("eqapply:eq_apply:manageAll") || isOwner(apply, currentUser());
	}

	/** 批量入参 ids 统一去空白、过滤空串 */
	private static List<String> splitIds(String ids) {
		return Arrays.stream(ids.split(","))
				.map(String::trim)
				.filter(id -> !id.isEmpty())
				.collect(java.util.stream.Collectors.toList());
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
		if (id == null || String.valueOf(id).isEmpty()) {
			return null;
		}
		return String.valueOf(id);
	}

	private String paramRemark(Map<String, Object> params) {
		return params == null || params.get("remark") == null ? "" : String.valueOf(params.get("remark"));
	}

}
