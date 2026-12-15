package org.jeecg.modules.eqboard.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.eqboard.mapper.EqBoardMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;

/**
 * @Description: 实验室资源运营看板
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Tag(name = "eq_board")
@RestController
@RequestMapping("/eqboard/eqBoard")
public class EqBoardController {

    @Autowired
    private EqBoardMapper boardMapper;

    /** 看板全量数据：一次请求返回概览、分布与趋势，减少页面轮询 */
    @Operation(summary = "eq_board-看板数据")
    @GetMapping(value = "/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> data = new HashMap<>();
        data.put("summary", boardMapper.summary());
        data.put("equipmentStatus", boardMapper.equipmentStatus());
        data.put("applyTrend", boardMapper.applyTrend());
        data.put("roomTop", boardMapper.roomTop());
        data.put("repairCost", boardMapper.repairCost());
        data.put("consumableTop", boardMapper.consumableTop());
        data.put("applyStatus", boardMapper.applyStatus());
        data.put("bookingStatus", boardMapper.bookingStatus());
        data.put("deptDistribution", boardMapper.deptDistribution());
        return Result.OK(data);
    }

    /** 统计报表：利用率、借用 TOP10、近 12 个月维修费用 */
    @Operation(summary = "eq_board-统计报表")
    @GetMapping(value = "/report")
    public Result<Map<String, Object>> report() {
        Map<String, Object> data = new HashMap<>();
        data.put("summary", boardMapper.reportSummary());
        data.put("utilization", boardMapper.utilization());
        data.put("borrowTop10", boardMapper.borrowTop10());
        data.put("repairMonthly", boardMapper.repairMonthly());
        return Result.OK(data);
    }

    /** 统计报表导出（Excel，三个工作表） */
    @Operation(summary = "eq_board-统计报表导出")
    @RequiresPermissions("eqreport:eq_report:export")
    @GetMapping(value = "/export")
    public void export(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=LabShare-Report.xlsx");
        try (Workbook workbook = new XSSFWorkbook()) {
            CellStyle head = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            head.setFont(bold);

            writeUtilization(workbook, head);
            writeBorrowTop10(workbook, head);
            writeRepairMonthly(workbook, head);

            workbook.write(response.getOutputStream());
        }
    }

    private void writeUtilization(Workbook workbook, CellStyle head) {
        Sheet sheet = workbook.createSheet("设备利用率");
        writeHead(sheet, head, new String[]{"设备编号", "设备名称", "设备总量", "借用数量", "利用率(%)"});
        int rowIndex = 1;
        for (Map<String, Object> item : boardMapper.utilization()) {
            Row row = sheet.createRow(rowIndex++);
            setCell(row, 0, item.get("code"));
            setCell(row, 1, item.get("name"));
            setCell(row, 2, item.get("totalNum"));
            setCell(row, 3, item.get("borrowNum"));
            setCell(row, 4, item.get("rate"));
        }
        autoSize(sheet, 5);
    }

    private void writeBorrowTop10(Workbook workbook, CellStyle head) {
        Sheet sheet = workbook.createSheet("借用TOP10");
        writeHead(sheet, head, new String[]{"排名", "设备名称", "申请单数", "借用数量"});
        List<Map<String, Object>> list = boardMapper.borrowTop10();
        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> item = list.get(i);
            Row row = sheet.createRow(i + 1);
            setCell(row, 0, i + 1);
            setCell(row, 1, item.get("name"));
            setCell(row, 2, item.get("cnt"));
            setCell(row, 3, item.get("totalNum"));
        }
        autoSize(sheet, 4);
    }

    private void writeRepairMonthly(Workbook workbook, CellStyle head) {
        Sheet sheet = workbook.createSheet("维修费用");
        writeHead(sheet, head, new String[]{"月份", "维修次数", "维修费用(元)"});
        int rowIndex = 1;
        for (Map<String, Object> item : boardMapper.repairMonthly()) {
            Row row = sheet.createRow(rowIndex++);
            setCell(row, 0, item.get("month"));
            setCell(row, 1, item.get("cnt"));
            setCell(row, 2, item.get("cost"));
        }
        autoSize(sheet, 3);
    }

    private void writeHead(Sheet sheet, CellStyle head, String[] titles) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            setCell(row, i, titles[i]);
            row.getCell(i).setCellStyle(head);
        }
    }

    private void setCell(Row row, int index, Object value) {
        if (value instanceof Number) {
            row.createCell(index).setCellValue(((Number) value).doubleValue());
        } else {
            row.createCell(index).setCellValue(value == null ? "" : String.valueOf(value));
        }
    }

    private void autoSize(Sheet sheet, int columns) {
        for (int i = 0; i < columns; i++) {
            sheet.autoSizeColumn(i);
            sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 1024, 12000));
        }
    }
}
