package org.jeecg.modules.eqconsumerecord.service.impl;

import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqconsumable.entity.EqConsumable;
import org.jeecg.modules.eqconsumable.mapper.EqConsumableMapper;
import org.jeecg.modules.eqcommon.constant.EqConsumeStatus;
import org.jeecg.modules.eqconsumerecord.entity.EqConsumeRecord;
import org.jeecg.modules.eqconsumerecord.mapper.EqConsumeRecordMapper;
import org.jeecg.modules.eqconsumerecord.service.IEqConsumeRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 耗材领用业务实现
 * 状态：0待发放 1已发放 2已驳回 3已退回
 * 库存口径：提交只校验不扣减，发放时才扣减，退回时回补。
 *
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Slf4j
@Service
public class EqConsumeRecordServiceImpl extends ServiceImpl<EqConsumeRecordMapper, EqConsumeRecord> implements IEqConsumeRecordService {

    private static final String PENDING = EqConsumeStatus.PENDING;
    private static final String ISSUED = EqConsumeStatus.ISSUED;
    private static final String REJECTED = EqConsumeStatus.REJECTED;
    private static final String RETURNED = EqConsumeStatus.RETURNED;
    private static final DateTimeFormatter NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private EqConsumableMapper consumableMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EqConsumeRecord submit(EqConsumeRecord record, LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
        if (record == null || record.getConsumableId() == null || record.getConsumableId().isEmpty()) {
            throw new JeecgBootException("请选择耗材");
        }
        int num = record.getNum() == null ? 0 : record.getNum();
        if (num <= 0) {
            throw new JeecgBootException("领用数量必须大于 0");
        }
        EqConsumable consumable = consumableMapper.selectById(record.getConsumableId());
        if (consumable == null || consumable.getDelFlag() != null && consumable.getDelFlag() == 1) {
            throw new JeecgBootException("耗材不存在或已删除");
        }
        if (!"1".equals(consumable.getStatus())) {
            throw new JeecgBootException("该耗材已停用，不能领用");
        }
        if (consumable.getAvailableNum() == null || consumable.getAvailableNum() < num) {
            throw new JeecgBootException("库存不足，当前可用 " + (consumable.getAvailableNum() == null ? 0 : consumable.getAvailableNum())
                    + " " + (consumable.getUnit() == null ? "" : consumable.getUnit()));
        }
        record.setId(null);
        record.setRecordNo(nextNo());
        record.setConsumableName(consumable.getConsumableName());
        record.setApplicantId(user.getId());
        record.setApplicantName(user.getRealname());
        record.setNum(num);
        record.setStatus(PENDING);
        record.setIssuer(null);
        record.setIssueTime(null);
        record.setCreateBy(user.getUsername());
        record.setCreateTime(new Date());
        record.setUpdateBy(null);
        record.setUpdateTime(null);
        record.setSysOrgCode(user.getOrgCode());
        record.setDelFlag(0);
        this.save(record);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void issue(String id, LoginUser user) {
        requireUser(user);
        EqConsumeRecord db = requireRecord(id);
        if (!PENDING.equals(db.getStatus())) {
            throw new JeecgBootException("只有待发放的领用单可以发放");
        }
        String locked = consumableMapper.lockById(db.getConsumableId());
        if (locked == null) {
            throw new JeecgBootException("耗材不存在或已删除");
        }
        Date now = new Date();
        // 先对单据做 0→1 的条件更新，再扣库存：并发/重复点击只有一个请求能改状态，
        // 其余请求更新 0 行后整体回滚，不会重复扣减同一张领用单。
        int cas = baseMapper.casIssue(id, user.getRealname(), now, user.getUsername(), now);
        if (cas == 0) {
            throw new JeecgBootException("单据状态已变更，请刷新后重试");
        }
        int updated = consumableMapper.deductStock(db.getConsumableId(), db.getNum());
        if (updated == 0) {
            throw new JeecgBootException("库存不足，发放失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(String id, String remark, LoginUser user) {
        requireUser(user);
        EqConsumeRecord db = requireRecord(id);
        if (!PENDING.equals(db.getStatus())) {
            throw new JeecgBootException("只有待发放的领用单可以驳回");
        }
        Date now = new Date();
        int cas = baseMapper.casReject(id, user.getRealname(), remark == null ? "" : remark,
                user.getUsername(), now);
        if (cas == 0) {
            throw new JeecgBootException("单据状态已变更，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBack(String id, LoginUser user) {
        requireUser(user);
        EqConsumeRecord db = requireRecord(id);
        if (!ISSUED.equals(db.getStatus())) {
            throw new JeecgBootException("只有已发放的领用单可以退回");
        }
        Date now = new Date();
        // 先 CAS 改状态（1→3）再回补库存，重复提交时只有一个请求能回补
        int cas = baseMapper.casReturn(id, user.getUsername(), now);
        if (cas == 0) {
            throw new JeecgBootException("单据状态已变更，请刷新后重试");
        }
        consumableMapper.restoreStock(db.getConsumableId(), db.getNum());
    }

    @Override
    public Map<String, Integer> statusCount(String createBy, String applicantId) {
        Map<String, Integer> result = new HashMap<>();
        result.put(PENDING, 0);
        result.put(ISSUED, 0);
        result.put(REJECTED, 0);
        result.put(RETURNED, 0);
        QueryWrapper<EqConsumeRecord> wrapper = new QueryWrapper<>();
        wrapper.select("status", "COUNT(*) AS cnt");
        if (createBy != null && !createBy.isEmpty()) {
            wrapper.and(w -> w.eq("create_by", createBy).or().eq("applicant_id", applicantId));
        }
        wrapper.groupBy("status");
        for (Map<String, Object> row : this.listMaps(wrapper)) {
            String status = String.valueOf(row.get("status"));
            Object cnt = row.get("cnt");
            result.put(status, cnt == null ? 0 : Integer.parseInt(String.valueOf(cnt)));
        }
        return result;
    }

    private EqConsumeRecord requireRecord(String id) {
        EqConsumeRecord db = this.getById(id);
        if (db == null) {
            throw new JeecgBootException("领用单不存在或已删除");
        }
        return db;
    }

    private void requireUser(LoginUser user) {
        if (user == null) {
            throw new JeecgBootException("登录状态已失效，请重新登录");
        }
    }

    private String nextNo() {
        for (int i = 0; i < 3; i++) {
            String no = "LY" + java.time.LocalDateTime.now().format(NO_TIME)
                    + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
            if (this.count(new QueryWrapper<EqConsumeRecord>().eq("record_no", no)) == 0) {
                return no;
            }
        }
        throw new JeecgBootException("领用单号生成冲突，请稍后重试");
    }
}
