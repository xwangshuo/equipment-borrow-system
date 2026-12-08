package org.jeecg.modules.equipment.controller;

import java.util.Arrays;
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
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.equipment.entity.EqCategory;
import org.jeecg.modules.equipment.service.IEqCategoryService;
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
 * @Description: eq_category
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.0
 */
@Tag(name="eq_category")
@RestController
@RequestMapping("/equipment/eqCategory")
@Slf4j
public class EqCategoryController extends JeecgController<EqCategory, IEqCategoryService> {
	@Autowired
	private IEqCategoryService eqCategoryService;
	@Autowired
	private IEqEquipmentService eqEquipmentService;
	
	/**
	 * 分页列表查询
	 *
	 * @param eqCategory
	 * @param pageNo
	 * @param pageSize
	 * @param req
	 * @return
	 */
	//@AutoLog(value = "eq_category-分页列表查询")
	@Operation(summary="eq_category-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<EqCategory>> queryPageList(EqCategory eqCategory,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {


        // 分类名称/编码按关键字模糊查
        String nameKeyword = eqCategory.getCategoryName();
        String codeKeyword = eqCategory.getCategoryCode();
        eqCategory.setCategoryName(null);
        eqCategory.setCategoryCode(null);
        QueryWrapper<EqCategory> queryWrapper = QueryGenerator.initQueryWrapper(eqCategory, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("category_name", nameKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(codeKeyword)) {
            queryWrapper.like("category_code", codeKeyword.trim());
        }
		Page<EqCategory> page = new Page<EqCategory>(pageNo, pageSize);
		IPage<EqCategory> pageList = eqCategoryService.page(page, queryWrapper);
		return Result.OK(pageList);
	}
	
	/**
	 *   添加
	 *
	 * @param eqCategory
	 * @return
	 */
	@AutoLog(value = "eq_category-添加")
	@Operation(summary="eq_category-添加")
	@RequiresPermissions("equipment:eq_category:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody EqCategory eqCategory) {
		eqCategory.setId(null);
		eqCategory.setCreateBy(null);
		eqCategory.setCreateTime(null);
		eqCategory.setUpdateBy(null);
		eqCategory.setUpdateTime(null);
		eqCategory.setSysOrgCode(null);
		eqCategory.setDelFlag(0);
		eqCategoryService.save(eqCategory);

		return Result.OK("添加成功！");
	}
	
	/**
	 *  编辑
	 *
	 * @param eqCategory
	 * @return
	 */
	@AutoLog(value = "eq_category-编辑")
	@Operation(summary="eq_category-编辑")
	@RequiresPermissions("equipment:eq_category:edit")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody EqCategory eqCategory) {
		EqCategory db = eqCategoryService.getById(eqCategory.getId());
		if (db == null) {
			return Result.error("分类不存在或已删除");
		}
		// 审计字段与删除标记以库内值为准
		eqCategory.setCreateBy(db.getCreateBy());
		eqCategory.setCreateTime(db.getCreateTime());
		eqCategory.setSysOrgCode(db.getSysOrgCode());
		eqCategory.setDelFlag(db.getDelFlag());
		eqCategoryService.updateById(eqCategory);
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除
	 *
	 * @param id
	 * @return
	 */
	@AutoLog(value = "eq_category-通过id删除")
	@Operation(summary="eq_category-通过id删除")
	@RequiresPermissions("equipment:eq_category:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		// 分类下还挂着设备时不允许删除，否则设备台账的“所属分类”会变成空值、首页分类库存对不上
		Long used = eqEquipmentService.count(new QueryWrapper<EqEquipment>().eq("category_id", id));
		if (used != null && used > 0) {
			return Result.error("该分类下还有 " + used + " 台设备，请先在设备台账里改分类或删除设备");
		}
		eqCategoryService.removeById(id);
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除
	 *
	 * @param ids
	 * @return
	 */
	@AutoLog(value = "eq_category-批量删除")
	@Operation(summary="eq_category-批量删除")
	@RequiresPermissions("equipment:eq_category:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		List<String> idList = splitIds(ids);
		if (idList.isEmpty()) {
			return Result.error("缺少有效ID");
		}
		for (String id : idList) {
			Long used = eqEquipmentService.count(new QueryWrapper<EqEquipment>().eq("category_id", id));
			if (used != null && used > 0) {
				return Result.error("所选分类中仍有分类挂着 " + used + " 台设备，请先调整设备分类");
			}
		}
		this.eqCategoryService.removeByIds(idList);
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 *
	 * @param id
	 * @return
	 */
	//@AutoLog(value = "eq_category-通过id查询")
	@Operation(summary="eq_category-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<EqCategory> queryById(@RequestParam(name="id",required=true) String id) {
		EqCategory eqCategory = eqCategoryService.getById(id);
		if(eqCategory==null) {
			return Result.error("未找到对应数据");
		}
		return Result.OK(eqCategory);
	}

    /**
    * 导出excel
    *
    * @param request
    * @param eqCategory
    */
    @RequiresPermissions("equipment:eq_category:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqCategory eqCategory) {
        return super.exportXls(request, eqCategory, EqCategory.class, "eq_category");
    }


    /**
      * 通过excel导入数据
    *
    * @param request
    * @param response
    * @return
    */
    @RequiresPermissions("equipment:eq_category:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqCategory.class);
    }

	/** 批量入参 ids 统一去空白、过滤空串 */
	private static List<String> splitIds(String ids) {
		return Arrays.stream(ids.split(","))
				.map(String::trim)
				.filter(id -> !id.isEmpty())
				.collect(Collectors.toList());
	}

}
