package org.jeecg.modules.eqrepair.controller;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.api.ISysBaseAPI;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.query.QueryRuleEnum;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.common.util.oConvertUtils;
import org.apache.shiro.SecurityUtils;
import org.jeecg.modules.eqrepair.entity.EqRepair;
import org.jeecg.modules.eqrepair.service.IEqRepairService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;

import org.jeecgframework.poi.excel.ExcelImportUtil;
import org.jeecgframework.poi.excel.def.NormalExcelConstants;
import org.jeecgframework.poi.excel.entity.ExportParams;
import org.jeecgframework.poi.excel.entity.ImportParams;
import org.jeecgframework.poi.excel.view.JeecgEntityExcelView;
import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;
import com.alibaba.fastjson.JSON;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.apache.shiro.authz.annotation.RequiresPermissions;
 /**
 * @Description: eq_repair
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Tag(name="eq_repair")
@RestController
@RequestMapping("/eqrepair/eqRepair")
@Slf4j
public class EqRepairController extends JeecgController<EqRepair, IEqRepairService> {
	@Autowired
	private IEqRepairService eqRepairService;
	@Autowired
	private IEqEquipmentService eqEquipmentService;
	
	/**
	 * 分页列表查询
	 *
	 * @param eqRepair
	 * @param pageNo
	 * @param pageSize
	 * @param req
	 * @return
	 */
	//@AutoLog(value = "eq_repair-分页列表查询")
	@Operation(summary="eq_repair-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<EqRepair>> queryPageList(EqRepair eqRepair,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {

		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		// 故障描述、维修费用属于内部台账：维修/验收/导出角色看全部，其他人只看自己报修的记录
		String faultKeyword = eqRepair.getFaultDesc();
		eqRepair.setFaultDesc(null);
        QueryWrapper<EqRepair> queryWrapper = QueryGenerator.initQueryWrapper(eqRepair, req.getParameterMap());
		if (oConvertUtils.isNotEmpty(faultKeyword)) {
			queryWrapper.like("fault_desc", faultKeyword.trim());
		}
		if (!canSeeAll()) {
			queryWrapper.eq("create_by", loginUser.getUsername());
		}
		Page<EqRepair> page = new Page<EqRepair>(pageNo, pageSize);
		IPage<EqRepair> pageList = eqRepairService.page(page, queryWrapper);
		return Result.OK(pageList);
	}

	/**
	 * 维修台账的数据范围：维修经办、验收、派单、导出与全量管理角色可见全部，
	 * 其余账号只看本人报修的记录（与详情接口口径一致）。
	 */
	private boolean canSeeAll() {
		org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
		return subject.isPermitted("eqrepair:eq_repair:handle")
				|| subject.isPermitted("eqrepair:eq_repair:edit")
				|| subject.isPermitted("eqrepair:eq_repair:dispatch")
				|| subject.isPermitted("eqrepair:eq_repair:check")
				|| subject.isPermitted("eqrepair:eq_repair:exportXls")
				|| subject.isPermitted("eqrepair:eq_repair:manageAll");
	}
	
	/**
	 *   添加
	 *
	 * @param eqRepair
	 * @return
	 */
	@AutoLog(value = "eq_repair-添加")
	@Operation(summary="eq_repair-添加")
	@RequiresPermissions("eqrepair:eq_repair:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody EqRepair eqRepair) {
		if (eqRepair == null || oConvertUtils.isEmpty(eqRepair.getEquipmentId())) {
			return Result.error("请选择要维修的设备");
		}
		// 状态、完成时间、维修日期由服务端统一落值，避免建单时直接填成已验收
		eqRepairService.register(eqRepair, currentUser());
		return Result.OK("添加成功！");
	}
	
	/**
	 *  完成维修（维修技术员）
	 *
	 * @param eqRepair
	 * @return
	 */
	@AutoLog(value = "eq_repair-完成维修")
	@Operation(summary="eq_repair-完成维修")
	@RequiresPermissions("eqrepair:eq_repair:handle")
	@PostMapping(value = "/handle")
	public Result<String> handle(@RequestBody EqRepair eqRepair) {
		if (eqRepair == null || oConvertUtils.isEmpty(eqRepair.getId())) {
			return Result.error("缺少维修记录ID");
		}
		// 只允许“待维修 → 已完工待验收”这一步，状态条件更新保证重复提交只有一个生效
		eqRepairService.finish(eqRepair.getId(), eqRepair.getCost(), eqRepair.getHandler(), currentUser());
		return Result.OK("维修已完成");
	}

	/**
	 *  接单派单（维修受理员）
	 */
	@AutoLog(value = "eq_repair-接单派单")
	@Operation(summary="eq_repair-接单派单")
	@RequiresPermissions("eqrepair:eq_repair:dispatch")
	@PostMapping(value = "/dispatch")
	public Result<String> dispatch(@RequestBody EqRepair body) {
		if (body == null || oConvertUtils.isEmpty(body.getId())) {
			return Result.error("缺少维修记录ID");
		}
		String handler = body.getHandler() == null ? null : body.getHandler().trim();
		if (oConvertUtils.isEmpty(handler)) {
			return Result.error("请填写维修人");
		}
		EqRepair db = eqRepairService.getById(body.getId());
		if (db == null) {
			return Result.error("未找到对应维修记录");
		}
		if (!"0".equals(db.getStatus())) {
			return Result.error("只有待处理的维修单可以派单");
		}
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		// 条件更新：并发完工后派单不会把状态回写回待维修
		if (!eqRepairService.assignHandler(body.getId(), handler, loginUser)) {
			return Result.error("单据状态已变更，请刷新后重试");
		}
		return Result.OK("已派单给 " + handler);
	}

	/**
	 *  维修验收（维修验收员）：验收通过后由 service 负责维修闭环，设备自动恢复为正常
	 */
	@AutoLog(value = "eq_repair-维修验收")
	@Operation(summary="eq_repair-维修验收")
	@RequiresPermissions("eqrepair:eq_repair:check")
	@PostMapping(value = "/check")
	public Result<String> check(@RequestBody EqRepair body) {
		if (body == null || oConvertUtils.isEmpty(body.getId())) {
			return Result.error("缺少维修记录ID");
		}
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		eqRepairService.accept(body.getId(), loginUser);
		return Result.OK("维修验收通过");
	}

	/**
	 *  编辑
	 *
	 * @param eqRepair
	 * @return
	 */
	@AutoLog(value = "eq_repair-编辑")
	@Operation(summary="eq_repair-编辑")
	@RequiresPermissions("eqrepair:eq_repair:edit")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody EqRepair eqRepair) {
		if (eqRepair == null || oConvertUtils.isEmpty(eqRepair.getId())) {
			return Result.error("缺少维修记录ID");
		}
		EqRepair db = eqRepairService.getById(eqRepair.getId());
		if (db == null) {
			return Result.error("未找到对应维修记录");
		}
		// 状态和归属设备只能由业务动作推进（完成维修/验收），编辑只允许改故障描述、费用、维修人这类信息，
		// 否则可以绕过验收把维修单直接改成“已验收”，设备状态也会对不上
		eqRepair.setStatus(db.getStatus());
		eqRepair.setEquipmentId(db.getEquipmentId());
		eqRepair.setFinishTime(db.getFinishTime());
		// 创建人/创建时间/部门/删除标记不接受请求体覆盖
		eqRepair.setCreateBy(db.getCreateBy());
		eqRepair.setCreateTime(db.getCreateTime());
		eqRepair.setSysOrgCode(db.getSysOrgCode());
		eqRepair.setDelFlag(db.getDelFlag());
		eqRepairService.updateById(eqRepair);
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除
	 *
	 * @param id
	 * @return
	 */
	@AutoLog(value = "eq_repair-通过id删除")
	@Operation(summary="eq_repair-通过id删除")
	@RequiresPermissions("eqrepair:eq_repair:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		eqRepairService.deleteRepair(id, currentUser());
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除
	 *
	 * @param ids
	 * @return
	 */
	@AutoLog(value = "eq_repair-批量删除")
	@Operation(summary="eq_repair-批量删除")
	@RequiresPermissions("eqrepair:eq_repair:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		List<String> idList = splitIds(ids);
		if (idList.isEmpty()) {
			return Result.error("缺少有效ID");
		}
		// 整批一个事务：先全量校验再删除，避免半删
		eqRepairService.deleteRepairs(idList, currentUser());
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 *
	 * @param id
	 * @return
	 */
	//@AutoLog(value = "eq_repair-通过id查询")
	@Operation(summary="eq_repair-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<EqRepair> queryById(@RequestParam(name="id",required=true) String id) {
		EqRepair eqRepair = eqRepairService.getById(id);
		if(eqRepair==null) {
			return Result.error("未找到对应数据");
		}
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		if (!canSeeAll()
				&& (eqRepair.getCreateBy() == null || !loginUser.getUsername().equals(eqRepair.getCreateBy()))) {
			return Result.error("无权查看该维修记录");
		}
		return Result.OK(eqRepair);
	}

	private LoginUser currentUser() {
		return (LoginUser) SecurityUtils.getSubject().getPrincipal();
	}

	/** 批量入参 ids 统一去空白、过滤空串 */
	private static List<String> splitIds(String ids) {
		return Arrays.stream(ids.split(","))
				.map(String::trim)
				.filter(id -> !id.isEmpty())
				.collect(Collectors.toList());
	}

    /**
    * 导出excel
    *
    * @param request
    * @param eqRepair
    */
    @RequiresPermissions("eqrepair:eq_repair:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqRepair eqRepair) {
        return super.exportXls(request, eqRepair, EqRepair.class, "eq_repair");
    }


    /**
      * 通过excel导入数据
    *
    * @param request
    * @param response
    * @return
    */
    @RequiresPermissions("eqrepair:eq_repair:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqRepair.class);
    }

}
