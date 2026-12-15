package org.jeecg.modules.eqequipment.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jeecg.common.api.vo.Result;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqcommon.constant.EqEquipmentStatus;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.apache.shiro.SecurityUtils;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.extern.slf4j.Slf4j;

import org.jeecg.common.system.base.controller.JeecgController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.apache.shiro.authz.annotation.RequiresPermissions;

 /**
 * @Description: eq_equipment
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V2.0
 */
@Tag(name="eq_equipment")
@RestController
@RequestMapping("/eqequipment/eqEquipment")
@Slf4j
public class EqEquipmentController extends JeecgController<EqEquipment, IEqEquipmentService> {
	@Autowired
	private IEqEquipmentService eqEquipmentService;
	@Autowired
	private IEqApplyService eqApplyService;
	@Autowired
	private EqStockLedgerService stockLedgerService;
	@Autowired
	private EqAuditLogService auditLogService;

	/**
	 * 分页列表查询
	 */
	@Operation(summary="eq_equipment-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<EqEquipment>> queryPageList(EqEquipment eqEquipment,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {
		// 编号/名称按关键字模糊查：QueryGenerator 默认是精确匹配，输“打印机”“EQ-0”都会查不到
		String codeKeyword = eqEquipment.getEquipmentCode();
		String nameKeyword = eqEquipment.getEquipmentName();
		eqEquipment.setEquipmentCode(null);
		eqEquipment.setEquipmentName(null);
		QueryWrapper<EqEquipment> queryWrapper = QueryGenerator.initQueryWrapper(eqEquipment, req.getParameterMap());
		if (oConvertUtils.isNotEmpty(codeKeyword)) {
			queryWrapper.like("equipment_code", codeKeyword.trim());
		}
		if (oConvertUtils.isNotEmpty(nameKeyword)) {
			queryWrapper.like("equipment_name", nameKeyword.trim());
		}
		Page<EqEquipment> page = new Page<EqEquipment>(pageNo, pageSize);
		IPage<EqEquipment> pageList = eqEquipmentService.page(page, queryWrapper);
		return Result.OK(pageList);
	}
	
	/**
	 *   添加：可借数量由后端按总数量初始化，不接受前端传值
	 */
	@AutoLog(value = "eq_equipment-添加")
	@Operation(summary="eq_equipment-添加")
	@RequiresPermissions("eqequipment:eq_equipment:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody EqEquipment eqEquipment) {
		if (eqEquipment == null) {
			return Result.error("设备信息不能为空");
		}
		if (oConvertUtils.isEmpty(eqEquipment.getEquipmentCode())) {
			return Result.error("请填写设备编号");
		}
		if (oConvertUtils.isEmpty(eqEquipment.getEquipmentName())) {
			return Result.error("请填写设备名称");
		}
		if (eqEquipment.getTotalNum() == null || eqEquipment.getTotalNum() <= 0) {
			return Result.error("总数量必须大于 0");
		}
		String code = eqEquipment.getEquipmentCode().trim();
		if (code.isEmpty()) {
			return Result.error("请填写设备编号");
		}
		// 台账编号是设备唯一标识：与导入路径保持同一口径，新增前必须查重，
		// 否则同编号多台账会让借用、维修记录挂到错误设备上。
		long sameCode = eqEquipmentService.count(new QueryWrapper<EqEquipment>().eq("equipment_code", code));
		if (sameCode > 0) {
			return Result.error("设备编号 " + code + " 已存在，请使用唯一编号");
		}
		eqEquipment.setEquipmentCode(code);
		String status = normalizeStatus(eqEquipment.getStatus());
		eqEquipment.setId(null);
		eqEquipment.setStatus(status);
		eqEquipment.setAvailableNum("1".equals(status) ? eqEquipment.getTotalNum() : 0);
		// 审计字段与删除标记由服务端定值，避免请求体带入
		eqEquipment.setCreateBy(null);
		eqEquipment.setCreateTime(null);
		eqEquipment.setUpdateBy(null);
		eqEquipment.setUpdateTime(null);
		eqEquipment.setSysOrgCode(null);
		eqEquipment.setDelFlag(0);
		eqEquipmentService.save(eqEquipment);

		return Result.OK("添加成功！");
	}
	
	/**
	 *  编辑：可借数量按“总数量 - 在借数量”重算，不允许前端直接改库存
	 */
	@AutoLog(value = "eq_equipment-编辑")
	@Operation(summary="eq_equipment-编辑")
	@RequiresPermissions("eqequipment:eq_equipment:edit")
	@Transactional(rollbackFor = Exception.class)
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody EqEquipment eqEquipment) {
		if (eqEquipment == null || oConvertUtils.isEmpty(eqEquipment.getId())) {
			return Result.error("缺少设备ID");
		}
		// 锁内重读，避免“编辑总量”与“借出/归还/报废”并发时按旧在借数重算可借量
		EqEquipment db = eqEquipmentService.lockAndGet(eqEquipment.getId());
		if (db == null) {
			return Result.error("设备不存在或已删除");
		}
		Integer total = eqEquipment.getTotalNum() == null ? db.getTotalNum() : eqEquipment.getTotalNum();
		if (total == null || total <= 0) {
			return Result.error("总数量必须大于 0");
		}
		int onLoan = eqApplyService.countOnLoan(eqEquipment.getId());
		if (total < onLoan) {
			return Result.error("总数量不能小于当前在借数量 " + onLoan + " 台");
		}
		if (!oConvertUtils.isEmpty(eqEquipment.getEquipmentCode())) {
			String code = eqEquipment.getEquipmentCode().trim();
			if (code.isEmpty()) {
				return Result.error("请填写设备编号");
			}
			if (!code.equals(db.getEquipmentCode())) {
				long sameCode = eqEquipmentService.count(new QueryWrapper<EqEquipment>()
						.eq("equipment_code", code).ne("id", db.getId()));
				if (sameCode > 0) {
					return Result.error("设备编号 " + code + " 已被其他台账占用");
				}
			}
			eqEquipment.setEquipmentCode(code);
		}
		String status = eqEquipment.getStatus() == null ? db.getStatus() : normalizeStatus(eqEquipment.getStatus());
		eqEquipment.setTotalNum(total);
		eqEquipment.setStatus(status);
		eqEquipment.setAvailableNum("1".equals(status) ? total - onLoan : 0);
		// 审计字段以库内值为准，不接受请求体覆盖
		eqEquipment.setCreateBy(db.getCreateBy());
		eqEquipment.setCreateTime(db.getCreateTime());
		eqEquipment.setSysOrgCode(db.getSysOrgCode());
		eqEquipment.setDelFlag(db.getDelFlag());
		eqEquipmentService.updateById(eqEquipment);
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		String traceId = java.util.UUID.randomUUID().toString().replace("-", "");
		stockLedgerService.recordChange(eqEquipment.getId(), "ADJUST", "EQUIPMENT", eqEquipment.getId(),
				loginUser, db, traceId);
		auditLogService.record(loginUser, "EQUIPMENT_EDIT", "EQUIPMENT", eqEquipment.getId(),
				db, eqEquipment, traceId);
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除：仍有未结束的借用申请时拒绝删除
	 */
	@AutoLog(value = "eq_equipment-通过id删除")
	@Operation(summary="eq_equipment-通过id删除")
	@RequiresPermissions("eqequipment:eq_equipment:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		int active = eqApplyService.countActiveByEquipment(id);
		if (active > 0) {
			List<String> nos = eqApplyService.activeApplyNos(id);
			return Result.error("该设备还有 " + active + " 条未结束的借用申请，不能删除"
					+ (nos.isEmpty() ? "" : "（" + String.join("、", nos) + "）"));
		}
		eqEquipmentService.removeById(id);
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除：逐台校验在途申请
	 */
	@AutoLog(value = "eq_equipment-批量删除")
	@Operation(summary="eq_equipment-批量删除")
	@RequiresPermissions("eqequipment:eq_equipment:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		List<String> blocked = new ArrayList<>();
		List<String> idList = splitIds(ids);
		if (idList.isEmpty()) {
			return Result.error("缺少有效ID");
		}
		for (String id : idList) {
			int active = eqApplyService.countActiveByEquipment(id);
			if (active > 0) {
				EqEquipment equipment = eqEquipmentService.getById(id);
				List<String> nos = eqApplyService.activeApplyNos(id);
				String name = equipment == null ? id : equipment.getEquipmentCode();
				blocked.add(nos.isEmpty() ? name : name + "（" + String.join("、", nos) + "）");
			}
		}
		if (!blocked.isEmpty()) {
			return Result.error("以下设备仍有未结束的借用申请，不能删除：" + String.join("、", blocked));
		}
		this.eqEquipmentService.removeByIds(idList);
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 */
	@Operation(summary="eq_equipment-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<EqEquipment> queryById(@RequestParam(name="id",required=true) String id) {
		EqEquipment eqEquipment = eqEquipmentService.getById(id);
		if(eqEquipment==null) {
			return Result.error("未找到对应数据");
		}
		return Result.OK(eqEquipment);
	}

    /**
    * 导出excel
    */
    @RequiresPermissions("eqequipment:eq_equipment:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqEquipment eqEquipment) {
        return super.exportXls(request, eqEquipment, EqEquipment.class, "eq_equipment");
    }

    /**
      * 通过excel导入数据
    */
    @RequiresPermissions("eqequipment:eq_equipment:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqEquipment.class);
    }

	/**
	 * 导入前处理：可借数量与状态由服务端重算，导入文件里的 available_num 一律不采信，
	 * 避免导入把库存写成与“总数-在借数”不符的值。
	 */
	@Override
	protected void beforeImport(List<EqEquipment> list) {
		if (list == null) {
			return;
		}
		int row = 0;
		Set<String> codes = new HashSet<>();
		for (EqEquipment equipment : list) {
			row++;
			if (oConvertUtils.isEmpty(equipment.getEquipmentCode()) || oConvertUtils.isEmpty(equipment.getEquipmentName())) {
				throw new JeecgBootException("第 " + row + " 行缺少设备编号或设备名称");
			}
			if (equipment.getTotalNum() == null || equipment.getTotalNum() <= 0) {
				throw new JeecgBootException("第 " + row + " 行总数量必须大于 0");
			}
			String code = equipment.getEquipmentCode().trim();
			if (!codes.add(code)) {
				throw new JeecgBootException("第 " + row + " 行设备编号 " + code + " 在文件内重复");
			}
			// 台账编号用于唯一识别设备，重复编号会造成借用/维修挂错设备
			Long exists = eqEquipmentService.count(new QueryWrapper<EqEquipment>().eq("equipment_code", code));
			if (exists != null && exists > 0) {
				throw new JeecgBootException("第 " + row + " 行设备编号 " + code + " 已存在，请勿重复导入");
			}
			String status = normalizeStatus(equipment.getStatus());
			equipment.setEquipmentCode(code);
			equipment.setId(null);
			equipment.setStatus(status);
			equipment.setAvailableNum("1".equals(status) ? equipment.getTotalNum() : 0);
			equipment.setDelFlag(0);
		}
	}

	/** 设备状态字典 equipment_status：1 正常 2 维修中 3 停用 4 报废，非法值按“正常”兜底 */
	private String normalizeStatus(String status) {
		if (oConvertUtils.isEmpty(status)) {
			return "1";
		}
		String value = status.trim();
		if (EqEquipmentStatus.isValid(value)) {
			return value;
		}
		log.warn("[设备台账] 非法设备状态 {}，已按正常处理", status);
		return "1";
	}

	/** 批量入参 ids 统一去空白、过滤空串 */
	private static List<String> splitIds(String ids) {
		return Arrays.stream(ids.split(","))
				.map(String::trim)
				.filter(id -> !id.isEmpty())
				.collect(java.util.stream.Collectors.toList());
	}

}
