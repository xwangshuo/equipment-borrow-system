package org.jeecg.modules.eqrecord.controller;

import java.util.Arrays;
import java.util.Collections;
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
import org.jeecg.common.system.vo.LoginUser;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.system.api.ISysBaseAPI;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.query.QueryRuleEnum;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqapply.entity.EqApply;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqrecord.entity.EqRecord;
import org.jeecg.modules.eqrecord.service.IEqRecordService;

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
 * @Description: eq_record
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Tag(name="eq_record")
@RestController
@RequestMapping("/eqrecord/eqRecord")
@Slf4j
public class EqRecordController extends JeecgController<EqRecord, IEqRecordService> {
	@Autowired
	private IEqRecordService eqRecordService;
	@Autowired
	private IEqApplyService eqApplyService;
	
	/**
	 * 分页列表查询
	 *
	 * @param eqRecord
	 * @param pageNo
	 * @param pageSize
	 * @param req
	 * @return
	 */
	//@AutoLog(value = "eq_record-分页列表查询")
	@Operation(summary="eq_record-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<EqRecord>> queryPageList(EqRecord eqRecord,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {


		// 经办人按关键字模糊查，避免必须输全名
		String operatorKeyword = eqRecord.getOperator();
		eqRecord.setOperator(null);
        QueryWrapper<EqRecord> queryWrapper = QueryGenerator.initQueryWrapper(eqRecord, req.getParameterMap());
		if (oConvertUtils.isNotEmpty(operatorKeyword)) {
			queryWrapper.like("operator", operatorKeyword.trim());
		}
		// 数据范围：审批、借还经办、审计导出人员可查看全部流水；普通用户只看自己申请产生的流水
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		boolean canSeeAll = canSeeAll();
		Page<EqRecord> page = new Page<EqRecord>(pageNo, pageSize);
		if (!canSeeAll) {
			String username = loginUser.getUsername();
			String userId = loginUser.getId();
			List<String> applyIds = eqApplyService.list(new QueryWrapper<EqApply>()
					.select("id")
					.and(w -> w.eq("create_by", username).or().eq("applicant_id", userId)))
					.stream().map(EqApply::getId).collect(Collectors.toList());
			if (applyIds.isEmpty()) {
				page.setRecords(Collections.emptyList());
				page.setTotal(0);
				return Result.OK(page);
			}
			queryWrapper.in("apply_id", applyIds);
		}
		queryWrapper.orderByDesc("borrow_time");
		IPage<EqRecord> pageList = eqRecordService.page(page, queryWrapper);
		return Result.OK(pageList);
	}
	
	/**
	 *   添加
	 *
	 * @param eqRecord
	 * @return
	 */
	@AutoLog(value = "eq_record-添加")
	@Operation(summary="eq_record-添加")
	@RequiresPermissions("eqrecord:eq_record:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody EqRecord eqRecord) {
		// 流水是审计记录：主键、审计字段、删除标记不接受请求体传值
		eqRecord.setId(null);
		eqRecord.setCreateBy(null);
		eqRecord.setCreateTime(null);
		eqRecord.setUpdateBy(null);
		eqRecord.setUpdateTime(null);
		eqRecord.setSysOrgCode(null);
		eqRecord.setDelFlag(0);
		eqRecordService.save(eqRecord);

		return Result.OK("添加成功！");
	}
	
	/**
	 *  编辑
	 *
	 * @param eqRecord
	 * @return
	 */
	@AutoLog(value = "eq_record-编辑")
	@Operation(summary="eq_record-编辑")
	@RequiresPermissions("eqrecord:eq_record:edit")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody EqRecord eqRecord) {
		if (eqRecord == null || oConvertUtils.isEmpty(eqRecord.getId())) {
			return Result.error("缺少流水ID");
		}
		EqRecord db = eqRecordService.getById(eqRecord.getId());
		if (db == null) {
			return Result.error("未找到对应流水");
		}
		// 流水是借出/归还自动生成的审计记录：只允许补改损坏说明，借还时间、超期标记、经办人等不受理
		db.setDamageDesc(eqRecord.getDamageDesc());
		db.setUpdateBy(SecurityUtils.getSubject().getPrincipal() == null ? null
				: ((LoginUser) SecurityUtils.getSubject().getPrincipal()).getUsername());
		db.setUpdateTime(new java.util.Date());
		eqRecordService.updateById(db);
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除
	 *
	 * @param id
	 * @return
	 */
	@AutoLog(value = "eq_record-通过id删除")
	@Operation(summary="eq_record-通过id删除")
	@RequiresPermissions("eqrecord:eq_record:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		eqRecordService.removeById(id);
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除
	 *
	 * @param ids
	 * @return
	 */
	@AutoLog(value = "eq_record-批量删除")
	@Operation(summary="eq_record-批量删除")
	@RequiresPermissions("eqrecord:eq_record:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		List<String> idList = splitIds(ids);
		if (idList.isEmpty()) {
			return Result.error("缺少有效ID");
		}
		this.eqRecordService.removeByIds(idList);
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 *
	 * @param id
	 * @return
	 */
	//@AutoLog(value = "eq_record-通过id查询")
	@Operation(summary="eq_record-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<EqRecord> queryById(@RequestParam(name="id",required=true) String id) {
		EqRecord eqRecord = eqRecordService.getById(id);
		if(eqRecord==null) {
			return Result.error("未找到对应数据");
		}
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		if (!canSeeAll()) {
			EqApply apply = eqApplyService.getById(eqRecord.getApplyId());
			if (apply == null || !loginUser.getUsername().equals(apply.getCreateBy())) {
				return Result.error("无权查看该借还记录");
			}
		}
		return Result.OK(eqRecord);
	}

	/**
	 * 借还流水的全量可见权限：审批、借还经办、审计导出与全量管理角色可见全部，
	 * 列表与详情共用这一口径。
	 */
	private boolean canSeeAll() {
		org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
		return subject.isPermitted("eqrecord:eq_record:add")
				|| subject.isPermitted("eqrecord:eq_record:edit")
				|| subject.isPermitted("eqrecord:eq_record:exportXls")
				|| subject.isPermitted("eqrecord:eq_record:manageAll")
				|| subject.isPermitted("eqapply:eq_apply:approve")
				|| subject.isPermitted("eqapply:eq_apply:approve2")
				|| subject.isPermitted("eqapply:eq_apply:approveSpecial")
				|| subject.isPermitted("eqapply:eq_apply:lend")
				|| subject.isPermitted("eqapply:eq_apply:manageAll");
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
    * @param eqRecord
    */
    @RequiresPermissions("eqrecord:eq_record:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqRecord eqRecord) {
        return super.exportXls(request, eqRecord, EqRecord.class, "eq_record");
    }


    /**
      * 通过excel导入数据
    *
    * @param request
    * @param response
    * @return
    */
    @RequiresPermissions("eqrecord:eq_record:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqRecord.class);
    }

}
