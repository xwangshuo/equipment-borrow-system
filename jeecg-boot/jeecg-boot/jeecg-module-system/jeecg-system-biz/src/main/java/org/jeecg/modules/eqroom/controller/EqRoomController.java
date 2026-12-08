package org.jeecg.modules.eqroom.controller;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.eqbooking.entity.EqBooking;
import org.jeecg.modules.eqbooking.service.IEqBookingService;
import org.jeecg.modules.eqroom.entity.EqRoom;
import org.jeecg.modules.eqroom.service.IEqRoomService;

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
 * @Description: 场地台账
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_room")
@RestController
@RequestMapping("/eqroom/eqRoom")
@Slf4j
public class EqRoomController extends JeecgController<EqRoom, IEqRoomService> {

    private static final Pattern TIME_PATTERN = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    @Autowired
    private IEqRoomService eqRoomService;
    @Autowired
    private IEqBookingService eqBookingService;

    @Operation(summary = "eq_room-分页列表查询")
    @GetMapping(value = "/list")
    public Result<IPage<EqRoom>> queryPageList(EqRoom eqRoom,
                                               @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                               @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                               HttpServletRequest req) {
        String codeKeyword = eqRoom.getRoomCode();
        String nameKeyword = eqRoom.getRoomName();
        eqRoom.setRoomCode(null);
        eqRoom.setRoomName(null);
        QueryWrapper<EqRoom> queryWrapper = QueryGenerator.initQueryWrapper(eqRoom, req.getParameterMap());
        if (oConvertUtils.isNotEmpty(codeKeyword)) {
            queryWrapper.like("room_code", codeKeyword.trim());
        }
        if (oConvertUtils.isNotEmpty(nameKeyword)) {
            queryWrapper.like("room_name", nameKeyword.trim());
        }
        queryWrapper.orderByAsc("room_type", "room_code");
        Page<EqRoom> page = new Page<EqRoom>(pageNo, pageSize);
        IPage<EqRoom> pageList = eqRoomService.page(page, queryWrapper);
        return Result.OK(pageList);
    }

    /** 预约页下拉：只返回开放中的场地 */
    @Operation(summary = "eq_room-开放场地列表")
    @GetMapping(value = "/availableList")
    public Result<List<EqRoom>> availableList() {
        return Result.OK(eqRoomService.listOpenRooms());
    }

    @AutoLog(value = "eq_room-添加场地")
    @Operation(summary = "eq_room-添加")
    @RequiresPermissions("eqroom:eq_room:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestBody EqRoom eqRoom) {
        if (eqRoom == null) {
            return Result.error("场地信息不能为空");
        }
        String error = validate(eqRoom, true);
        if (error != null) {
            return Result.error(error);
        }
        eqRoom.setId(null);
        eqRoom.setStatus(normalizeStatus(eqRoom.getStatus()));
        eqRoom.setCapacity(eqRoom.getCapacity() == null || eqRoom.getCapacity() < 0 ? 0 : eqRoom.getCapacity());
        eqRoom.setCreateBy(null);
        eqRoom.setCreateTime(null);
        eqRoom.setUpdateBy(null);
        eqRoom.setUpdateTime(null);
        eqRoom.setSysOrgCode(null);
        eqRoom.setDelFlag(0);
        eqRoomService.save(eqRoom);
        return Result.OK("添加成功！");
    }

    @AutoLog(value = "eq_room-编辑")
    @Operation(summary = "eq_room-编辑")
    @RequiresPermissions("eqroom:eq_room:edit")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody EqRoom eqRoom) {
        if (eqRoom == null || oConvertUtils.isEmpty(eqRoom.getId())) {
            return Result.error("缺少场地ID");
        }
        EqRoom db = eqRoomService.getById(eqRoom.getId());
        if (db == null) {
            return Result.error("场地不存在或已删除");
        }
        String error = validate(eqRoom, false);
        if (error != null) {
            return Result.error(error);
        }
        eqRoom.setStatus(eqRoom.getStatus() == null ? db.getStatus() : normalizeStatus(eqRoom.getStatus()));
        eqRoom.setCreateBy(db.getCreateBy());
        eqRoom.setCreateTime(db.getCreateTime());
        eqRoom.setSysOrgCode(db.getSysOrgCode());
        eqRoom.setDelFlag(db.getDelFlag());
        eqRoomService.updateById(eqRoom);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "eq_room-通过id删除")
    @Operation(summary = "eq_room-通过id删除")
    @RequiresPermissions("eqroom:eq_room:delete")
    @DeleteMapping(value = "/delete")
    public Result<String> delete(@RequestParam(name = "id", required = true) String id) {
        EqRoom room = eqRoomService.getById(id);
        if (room == null) {
            return Result.error("场地不存在或已删除");
        }
        long active = eqBookingService.countActiveByRoom(id);
        if (active > 0) {
            return Result.error("该场地还有 " + active + " 条有效预约，不能删除");
        }
        eqRoomService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "eq_room-批量删除")
    @Operation(summary = "eq_room-批量删除")
    @RequiresPermissions("eqroom:eq_room:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids", required = true) String ids) {
        List<String> idList = splitIds(ids);
        if (idList.isEmpty()) {
            return Result.error("缺少有效ID");
        }
        for (String id : idList) {
            long active = eqBookingService.countActiveByRoom(id);
            if (active > 0) {
                EqRoom room = eqRoomService.getById(id);
                return Result.error("场地 " + (room == null ? id : room.getRoomName()) + " 还有 " + active + " 条有效预约，不能删除");
            }
        }
        eqRoomService.removeByIds(idList);
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "eq_room-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<EqRoom> queryById(@RequestParam(name = "id", required = true) String id) {
        EqRoom eqRoom = eqRoomService.getById(id);
        if (eqRoom == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(eqRoom);
    }

    @RequiresPermissions("eqroom:eq_room:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, EqRoom eqRoom) {
        return super.exportXls(request, eqRoom, EqRoom.class, "eq_room");
    }

    @RequiresPermissions("eqroom:eq_room:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, EqRoom.class);
    }

    @Override
    protected void beforeImport(List<EqRoom> list) {
        if (list == null) {
            return;
        }
        int row = 0;
        for (EqRoom room : list) {
            row++;
            if (oConvertUtils.isEmpty(room.getRoomCode()) || oConvertUtils.isEmpty(room.getRoomName())) {
                throw new org.jeecg.common.exception.JeecgBootException("第 " + row + " 行缺少场地编号或场地名称");
            }
            String error = validate(room, true);
            if (error != null) {
                throw new org.jeecg.common.exception.JeecgBootException("第 " + row + " 行：" + error);
            }
            room.setId(null);
            room.setStatus(normalizeStatus(room.getStatus()));
            room.setDelFlag(0);
        }
    }

    /** 场地基本校验：编号唯一、开放时间格式、结束晚于开始 */
    private String validate(EqRoom room, boolean checkCodeUnique) {
        if (oConvertUtils.isEmpty(room.getRoomCode())) {
            return "请填写场地编号";
        }
        if (oConvertUtils.isEmpty(room.getRoomName())) {
            return "请填写场地名称";
        }
        if (checkCodeUnique) {
            Long exists = eqRoomService.count(new QueryWrapper<EqRoom>().eq("room_code", room.getRoomCode().trim()));
            if (exists != null && exists > 0) {
                return "场地编号 " + room.getRoomCode().trim() + " 已存在";
            }
        }
        if (room.getCapacity() != null && room.getCapacity() < 0) {
            return "容纳人数不能为负数";
        }
        String start = oConvertUtils.isEmpty(room.getOpenStart()) ? "08:00" : room.getOpenStart().trim();
        String end = oConvertUtils.isEmpty(room.getOpenEnd()) ? "22:00" : room.getOpenEnd().trim();
        if (!TIME_PATTERN.matcher(start).matches() || !TIME_PATTERN.matcher(end).matches()) {
            return "开放时间格式应为 HH:mm";
        }
        if (end.compareTo(start) <= 0) {
            return "开放结束时间必须晚于开始时间";
        }
        room.setOpenStart(start);
        room.setOpenEnd(end);
        return null;
    }

    private String normalizeStatus(String status) {
        if ("2".equals(status) || "3".equals(status)) {
            return status;
        }
        return "1";
    }

    private static List<String> splitIds(String ids) {
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }
}
