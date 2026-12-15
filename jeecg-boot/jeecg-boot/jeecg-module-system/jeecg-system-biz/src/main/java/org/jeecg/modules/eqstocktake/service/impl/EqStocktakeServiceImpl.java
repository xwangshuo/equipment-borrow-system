package org.jeecg.modules.eqstocktake.service.impl;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.jeecg.modules.eqequipment.entity.EqEquipment;
import org.jeecg.modules.eqequipment.service.IEqEquipmentService;
import org.jeecg.modules.eqkernel.service.EqAuditLogService;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.jeecg.modules.eqkernel.service.EqStockLedgerService;
import org.jeecg.modules.eqstocktake.entity.EqStocktake;
import org.jeecg.modules.eqstocktake.entity.EqStocktakeItem;
import org.jeecg.modules.eqstocktake.mapper.EqStocktakeItemMapper;
import org.jeecg.modules.eqstocktake.mapper.EqStocktakeMapper;
import org.jeecg.modules.eqstocktake.service.IEqStocktakeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 盘点业务实现
 * 状态：0进行中 1已完成
 * 完成盘点时按差异同步设备台账总量，盘盈补记、盘亏核减。
 *
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Slf4j
@Service
public class EqStocktakeServiceImpl extends ServiceImpl<EqStocktakeMapper, EqStocktake> implements IEqStocktakeService {

    private static final String RUNNING = "0";
    private static final String FINISHED = "1";
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private EqStocktakeMapper stocktakeMapper;
    @Autowired
    private EqStocktakeItemMapper itemMapper;
    @Autowired
    private IEqEquipmentService equipmentService;
    @Autowired
    private IEqApplyService eqApplyService;
    @Autowired
    private EqStateLogService stateLogService;
    @Autowired
    private EqAuditLogService auditLogService;
    @Autowired
    private EqStockLedgerService stockLedgerService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqStocktake createTask(EqStocktake task, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (task == null || task.getStocktakeName() == null || task.getStocktakeName().trim().isEmpty()) {
            throw new JeecgBootException("请填写盘点名称");
        }
        String scope = task.getScope();
        if (!"2".equals(scope) && !"3".equals(scope)) {
            scope = "1";
        }
        if (!"1".equals(scope) && (task.getScopeValue() == null || task.getScopeValue().trim().isEmpty())) {
            throw new JeecgBootException("按分类或按位置盘点时必须填写范围");
        }
        QueryWrapper<EqEquipment> wrapper = new QueryWrapper<>();
        wrapper.eq("del_flag", 0).ne("status", "4");
        if ("2".equals(scope)) {
            String categoryId = stocktakeMapper.findCategoryId(task.getScopeValue().trim());
            if (categoryId == null) {
                throw new JeecgBootException("分类 " + task.getScopeValue() + " 不存在");
            }
            wrapper.eq("category_id", categoryId);
        } else if ("3".equals(scope)) {
            wrapper.like("location", task.getScopeValue().trim());
        }
        List<EqEquipment> equipmentList = equipmentService.list(wrapper);
        if (equipmentList.isEmpty()) {
            throw new JeecgBootException("该范围内没有需要盘点的资产");
        }

        Date now = new Date();
        task.setId(null);
        task.setStocktakeNo(nextNo());
        task.setScope(scope);
        task.setStatus(RUNNING);
        task.setTotalCount(equipmentList.size());
        task.setNormalCount(0);
        task.setProfitCount(0);
        task.setLossCount(0);
        task.setOperator(null);
        task.setFinishTime(null);
        task.setCreateBy(user.getUsername());
        task.setCreateTime(now);
        task.setUpdateBy(null);
        task.setUpdateTime(null);
        task.setSysOrgCode(user.getOrgCode());
        task.setDelFlag(0);
        this.save(task);

        List<EqStocktakeItem> items = new ArrayList<>();
        for (EqEquipment equipment : equipmentList) {
            EqStocktakeItem item = new EqStocktakeItem();
            item.setStocktakeId(task.getId());
            item.setEquipmentId(equipment.getId());
            item.setEquipmentName(equipment.getEquipmentName());
            item.setLocation(equipment.getLocation());
            item.setBookNum(equipment.getTotalNum() == null ? 0 : equipment.getTotalNum());
            item.setDiffNum(0);
            item.setResult("0");
            item.setCreateBy(user.getUsername());
            item.setCreateTime(now);
            item.setDelFlag(0);
            items.add(item);
        }
        for (EqStocktakeItem item : items) {
            itemMapper.insert(item);
        }
        return task;
    }

    @Override
    public List<EqStocktakeItem> listItems(String stocktakeId) {
        QueryWrapper<EqStocktakeItem> wrapper = new QueryWrapper<>();
        wrapper.eq("stocktake_id", stocktakeId).orderByAsc("location", "equipment_name");
        return itemMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordItem(String itemId, Integer actualNum, String remark, LoginUser user) {
        requireUser(user);
        EqStocktakeItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new JeecgBootException("盘点明细不存在");
        }
        EqStocktake task = this.getById(item.getStocktakeId());
        if (task == null) {
            throw new JeecgBootException("盘点任务不存在");
        }
        if (!RUNNING.equals(task.getStatus())) {
            throw new JeecgBootException("盘点已完成，不能再录入");
        }
        if (actualNum == null || actualNum < 0) {
            throw new JeecgBootException("实盘数量不能为空或负数");
        }
        int diff = actualNum - (item.getBookNum() == null ? 0 : item.getBookNum());
        item.setActualNum(actualNum);
        item.setDiffNum(diff);
        item.setResult(diff > 0 ? "2" : (diff < 0 ? "3" : "1"));
        item.setRemark(remark == null ? item.getRemark() : remark);
        item.setUpdateBy(user.getUsername());
        item.setUpdateTime(new Date());
        itemMapper.updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(String stocktakeId, LoginUser user) {
        requireUser(user);
        EqStocktake task = this.getById(stocktakeId);
        if (task == null) {
            throw new JeecgBootException("盘点任务不存在");
        }
        if (!RUNNING.equals(task.getStatus())) {
            throw new JeecgBootException("盘点已完成");
        }
        String oldStatus = task.getStatus();
        String traceId = UUID.randomUUID().toString().replace("-", "");
        List<EqStocktakeItem> items = listItems(stocktakeId);
        int unchecked = 0;
        for (EqStocktakeItem item : items) {
            if ("0".equals(item.getResult()) || item.getActualNum() == null) {
                unchecked++;
            }
        }
        if (unchecked > 0) {
            throw new JeecgBootException("还有 " + unchecked + " 项资产未录入实盘数量，不能完成盘点");
        }

        int normal = 0;
        int profit = 0;
        int loss = 0;
        for (EqStocktakeItem item : items) {
            int diff = item.getDiffNum() == null ? 0 : item.getDiffNum();
            if (diff == 0) {
                normal++;
                continue;
            }
            if (diff > 0) {
                profit++;
            } else {
                loss++;
            }
            // 先锁设备行，再读总量/在借数：与借出、归还、报废使用同一把锁，避免盘亏把总量压到在借数以下
            EqEquipment equipment = equipmentService.lockAndGet(item.getEquipmentId());
            if (equipment == null) {
                throw new JeecgBootException("盘点设备不存在或已删除：" + item.getEquipmentId());
            }
            int total = equipment.getTotalNum() == null ? 0 : equipment.getTotalNum();
            int onLoan = eqApplyService.countOnLoan(item.getEquipmentId());
            int newTotal = total + diff;
            if (newTotal < 0 || newTotal < onLoan) {
                throw new JeecgBootException("设备[" + equipment.getEquipmentName() + "]盘亏后总量 "
                        + newTotal + " 台，低于当前在借 " + onLoan + " 台；请先催还或修正实盘数");
            }
            itemMapper.adjustTotal(item.getEquipmentId(), diff, onLoan);
            stockLedgerService.recordChange(item.getEquipmentId(), diff > 0 ? "STOCK_GAIN" : "STOCK_LOSS",
                    "STOCKTAKE", stocktakeId, user, equipment, traceId);
        }
        Date now = new Date();
        task.setStatus(FINISHED);
        task.setNormalCount(normal);
        task.setProfitCount(profit);
        task.setLossCount(loss);
        task.setTotalCount(items.size());
        task.setOperator(user.getRealname());
        task.setFinishTime(now);
        task.setUpdateBy(user.getUsername());
        task.setUpdateTime(now);
        // CAS 收口：两个并发“完成”只有一个能写入，另一个回滚已做的库存调整
        if (stocktakeMapper.casFinish(task) == 0) {
            throw new JeecgBootException("盘点已完成，请勿重复提交");
        }
        stateLogService.record("STOCKTAKE", stocktakeId, oldStatus, "FINISH", FINISHED, user, traceId);
        auditLogService.record(user, "STOCKTAKE_FINISH", "STOCKTAKE", stocktakeId,
                stocktakeSnapshot(task, oldStatus), stocktakeSnapshot(task, FINISHED), traceId);
    }

    private void requireUser(LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
    }

    @Override
    public int countChecked(String stocktakeId) {
        return stocktakeMapper.countChecked(stocktakeId);
    }

    private String nextNo() {
        for (int i = 0; i < 3; i++) {
            String no = "PD" + java.time.LocalDateTime.now().format(NO_TIME)
                    + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (this.count(new QueryWrapper<EqStocktake>().eq("stocktake_no", no)) == 0) {
                return no;
            }
        }
        throw new JeecgBootException("盘点单号生成冲突，请稍后重试");
    }

    private Map<String, Object> stocktakeSnapshot(EqStocktake task, String status) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("id", task.getId());
        snapshot.put("status", status);
        snapshot.put("totalCount", task.getTotalCount());
        snapshot.put("normalCount", task.getNormalCount());
        snapshot.put("profitCount", task.getProfitCount());
        snapshot.put("lossCount", task.getLossCount());
        snapshot.put("operator", task.getOperator());
        return snapshot;
    }
}
