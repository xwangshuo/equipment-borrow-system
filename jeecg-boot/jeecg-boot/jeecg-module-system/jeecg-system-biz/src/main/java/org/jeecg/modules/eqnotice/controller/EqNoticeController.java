package org.jeecg.modules.eqnotice.controller;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import org.jeecg.modules.eqnotice.entity.EqNotice;
import org.jeecg.modules.eqnotice.entity.EqNoticeRead;
import org.jeecg.modules.eqnotice.mapper.EqNoticeReadMapper;
import org.jeecg.modules.eqnotice.service.IEqNoticeService;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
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
 * @Description: eq_notice
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Tag(name="eq_notice")
@RestController
@RequestMapping("/eqnotice/eqNotice")
@Slf4j
public class EqNoticeController extends JeecgController<EqNotice, IEqNoticeService> {
	@Autowired
	private IEqNoticeService eqNoticeService;
	@Autowired
	private EqNoticeReadMapper noticeReadMapper;
	
	/**
	 * 分页列表查询
	 *
	 * @param eqNotice
	 * @param pageNo
	 * @param pageSize
	 * @param req
	 * @return
	 */
	//@AutoLog(value = "eq_notice-分页列表查询")
	@Operation(summary="eq_notice-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<EqNotice>> queryPageList(EqNotice eqNotice,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {


		// 标题按关键字模糊查：原来走精确匹配，输入“超期”一条都搜不到
		String titleKeyword = eqNotice.getTitle();
		eqNotice.setTitle(null);
		// 阅读状态不能只查 eq_notice.is_read：全员公告的已读在 eq_notice_read 明细里
		String readFilter = eqNotice.getIsRead();
		eqNotice.setIsRead(null);
        QueryWrapper<EqNotice> queryWrapper = QueryGenerator.initQueryWrapper(eqNotice, req.getParameterMap());
		if (oConvertUtils.isNotEmpty(titleKeyword)) {
			queryWrapper.like("title", titleKeyword.trim());
		}
		// 数据范围：通知管理员、统计导出人员可查看全部；普通用户只看自己的通知和全员公告
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		if (!canSeeAll()) {
			queryWrapper.and(w -> w.eq("user_id", loginUser.getId()).or().isNull("user_id"));
		}
		if ("0".equals(readFilter)) {
			// 未读：指定给我的未读，或全员公告里没有我的已读明细
			queryWrapper.and(w -> w.and(t -> t.isNotNull("user_id").eq("is_read", "0"))
					.or(t -> t.isNull("user_id")
							.apply("NOT EXISTS (SELECT 1 FROM eq_notice_read r WHERE r.notice_id = eq_notice.id AND r.user_id = {0})", loginUser.getId())));
		} else if ("1".equals(readFilter)) {
			queryWrapper.and(w -> w.and(t -> t.isNotNull("user_id").eq("is_read", "1"))
					.or(t -> t.isNull("user_id")
							.apply("EXISTS (SELECT 1 FROM eq_notice_read r WHERE r.notice_id = eq_notice.id AND r.user_id = {0})", loginUser.getId())));
		}
		queryWrapper.orderByDesc("create_time");
		Page<EqNotice> page = new Page<EqNotice>(pageNo, pageSize);
		IPage<EqNotice> pageList = eqNoticeService.page(page, queryWrapper);
		fillReadState(pageList.getRecords(), loginUser);
		return Result.OK(pageList);
	}

	/** 全员公告在 eq_notice 里只有一条共享记录，已读状态按 eq_notice_read 回填到当前用户 */
	private void fillReadState(List<EqNotice> records, LoginUser loginUser) {
		if (records == null || records.isEmpty() || loginUser == null) {
			return;
		}
		List<String> broadcastIds = records.stream()
				.filter(n -> n.getUserId() == null && n.getId() != null)
				.map(EqNotice::getId)
				.collect(Collectors.toList());
		if (broadcastIds.isEmpty()) {
			return;
		}
		Set<String> readIds = new HashSet<>(noticeReadMapper.listReadNoticeIds(loginUser.getId(), broadcastIds));
		for (EqNotice notice : records) {
			if (notice.getUserId() == null) {
				notice.setIsRead(readIds.contains(notice.getId()) ? "1" : "0");
			}
		}
	}
	
	/**
	 *   添加
	 *
	 * @param eqNotice
	 * @return
	 */
	@AutoLog(value = "eq_notice-添加")
	@Operation(summary="eq_notice-添加")
	@RequiresPermissions("eqnotice:eq_notice:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody EqNotice eqNotice) {
		// 接收人为空 = 全员公告；空串统一归一为 null，否则列表的 user_id is null 条件命中不到
		if (oConvertUtils.isEmpty(eqNotice.getUserId())) {
			eqNotice.setUserId(null);
		}
		// 新通知一律未读，审计字段与删除标记由服务端定值
		eqNotice.setIsRead("0");
		eqNotice.setId(null);
		eqNotice.setCreateBy(null);
		eqNotice.setCreateTime(null);
		eqNotice.setUpdateBy(null);
		eqNotice.setUpdateTime(null);
		eqNotice.setSysOrgCode(null);
		eqNotice.setDelFlag(0);
		eqNoticeService.save(eqNotice);

		return Result.OK("添加成功！");
	}
	
	/**
	 *  标记通知已读（本人或通知管理员）
	 *
	 * @param id
	 * @return
	 */
	@AutoLog(value = "eq_notice-标记已读")
	@Operation(summary="eq_notice-标记已读")
	@PostMapping(value = "/read")
	public Result<String> read(@RequestBody EqNotice body) {
		String id = body == null ? null : body.getId();
		if (oConvertUtils.isEmpty(id)) {
			return Result.error("缺少通知ID");
		}
		EqNotice notice = eqNoticeService.getById(id);
		if (notice == null) {
			return Result.error("未找到对应通知");
		}
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		boolean canManage = SecurityUtils.getSubject().isPermitted("eqnotice:eq_notice:edit");
		if (!canManage && notice.getUserId() != null
				&& !notice.getUserId().equals(loginUser.getId())) {
			return Result.error("只能操作自己的通知");
		}
		if (noticeReadMapper.countRead(id, loginUser.getId()) == 0) {
			EqNoticeRead read = new EqNoticeRead()
					.setId(UUID.randomUUID().toString().replace("-", ""))
					.setNoticeId(id)
					.setUserId(loginUser.getId())
					.setReadTime(new Date());
			noticeReadMapper.insert(read);
		}
		// 指定接收人的通知仍保留单条 is_read；全员公告不能用共享字段标记，否则一人已读全员已读
		if (notice.getUserId() != null) {
			notice.setIsRead("1");
			eqNoticeService.updateById(notice);
		}
		return Result.OK("已标记为已读");
	}

	/**
	 * 通知已读统计：指定接收人按 1 人计算，全员公告按启用用户数计算
	 */
	@Operation(summary="eq_notice-已读统计")
	@GetMapping(value = "/readStats")
	public Result<Map<String, Object>> readStats(@RequestParam(name="noticeId") String noticeId) {
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		if (!canManageNotices()) {
			return Result.error("无权查看已读统计");
		}
		EqNotice notice = eqNoticeService.getById(noticeId);
		if (notice == null) {
			return Result.error("未找到对应通知");
		}
		int total = notice.getUserId() == null ? noticeReadMapper.countActiveUsers() : 1;
		int read = noticeReadMapper.countReaders(noticeId);
		if (notice.getUserId() != null && read == 0 && "1".equals(notice.getIsRead())) {
			read = 1;
		}
		read = Math.min(read, total);
		Map<String, Object> data = new HashMap<>();
		data.put("noticeId", noticeId);
		data.put("total", total);
		data.put("read", read);
		data.put("unread", Math.max(total - read, 0));
		data.put("rate", total == 0 ? 0 : Math.round(read * 100.0 / total));
		return Result.OK(data);
	}

	/**
	 *  编辑
	 *
	 * @param eqNotice
	 * @return
	 */
	@AutoLog(value = "eq_notice-编辑")
	@Operation(summary="eq_notice-编辑")
	@RequiresPermissions("eqnotice:eq_notice:edit")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody EqNotice eqNotice) {
		if (eqNotice == null || oConvertUtils.isEmpty(eqNotice.getId())) {
			return Result.error("缺少通知ID");
		}
		EqNotice db = eqNoticeService.getById(eqNotice.getId());
		if (db == null) {
			return Result.error("未找到对应通知");
		}
		// 审计字段与已读标记以库内值为准：已读只能由“标记已读”动作修改
		eqNotice.setCreateBy(db.getCreateBy());
		eqNotice.setCreateTime(db.getCreateTime());
		eqNotice.setSysOrgCode(db.getSysOrgCode());
		eqNotice.setDelFlag(db.getDelFlag());
		eqNotice.setIsRead(db.getIsRead());
		// 接收人/关联借用单清空要真正落 NULL（MP 默认跳过 null 字段），用一条带 set 的更新同时完成
		boolean clearReceiver = oConvertUtils.isEmpty(eqNotice.getUserId());
		if (clearReceiver) {
			eqNotice.setUserId(null);
		}
		boolean clearApply = oConvertUtils.isEmpty(eqNotice.getApplyId());
		if (clearApply) {
			eqNotice.setApplyId(null);
		}
		eqNoticeService.update(eqNotice, Wrappers.<EqNotice>lambdaUpdate()
				.eq(EqNotice::getId, eqNotice.getId())
				.set(clearReceiver, EqNotice::getUserId, null)
				.set(clearApply, EqNotice::getApplyId, null));
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除
	 *
	 * @param id
	 * @return
	 */
	@AutoLog(value = "eq_notice-通过id删除")
	@Operation(summary="eq_notice-通过id删除")
	@RequiresPermissions("eqnotice:eq_notice:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		eqNoticeService.removeById(id);
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除
	 *
	 * @param ids
	 * @return
	 */
	@AutoLog(value = "eq_notice-批量删除")
	@Operation(summary="eq_notice-批量删除")
	@RequiresPermissions("eqnotice:eq_notice:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		List<String> idList = splitIds(ids);
		if (idList.isEmpty()) {
			return Result.error("缺少有效ID");
		}
		this.eqNoticeService.removeByIds(idList);
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 *
	 * @param id
	 * @return
	 */
	//@AutoLog(value = "eq_notice-通过id查询")
	@Operation(summary="eq_notice-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<EqNotice> queryById(@RequestParam(name="id",required=true) String id) {
		EqNotice eqNotice = eqNoticeService.getById(id);
		if(eqNotice==null) {
			return Result.error("未找到对应数据");
		}
		LoginUser loginUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
		if (loginUser == null) {
			return Result.error("未登录或登录已过期");
		}
		boolean canManage = canSeeAll();
		if (!canManage && eqNotice.getUserId() != null
				&& !eqNotice.getUserId().equals(loginUser.getId())) {
			return Result.error("只能查看自己的通知");
		}
		return Result.OK(eqNotice);
	}

	/**
	 * 通知的全量可见权限：通知管理、统计导出与全量查看角色可见全部，
	 * 列表与详情共用这一口径，避免“列表看得到、详情被拦”。
	 */
	private boolean canSeeAll() {
		org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
		return subject.isPermitted("eqnotice:eq_notice:add")
				|| subject.isPermitted("eqnotice:eq_notice:edit")
				|| subject.isPermitted("eqnotice:eq_notice:delete")
				|| subject.isPermitted("eqnotice:eq_notice:exportXls")
				|| subject.isPermitted("eqnotice:eq_notice:manageAll");
	}

	/** 通知管理员：能发布/编辑/删除，才允许查看全量已读统计 */
	private boolean canManageNotices() {
		org.apache.shiro.subject.Subject subject = SecurityUtils.getSubject();
		return subject.isPermitted("eqnotice:eq_notice:add")
				|| subject.isPermitted("eqnotice:eq_notice:edit")
				|| subject.isPermitted("eqnotice:eq_notice:delete")
				|| subject.isPermitted("eqnotice:eq_notice:manageAll");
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
    * @param eqNotice
    */
    @RequiresPermissions("eqnotice:eq_notice:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqNotice eqNotice) {
        return super.exportXls(request, eqNotice, EqNotice.class, "eq_notice");
    }


    /**
      * 通过excel导入数据
    *
    * @param request
    * @param response
    * @return
    */
    @RequiresPermissions("eqnotice:eq_notice:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqNotice.class);
    }

}
