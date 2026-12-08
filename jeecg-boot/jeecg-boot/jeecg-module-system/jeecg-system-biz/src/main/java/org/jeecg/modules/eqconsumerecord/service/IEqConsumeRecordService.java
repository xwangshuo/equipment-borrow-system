package org.jeecg.modules.eqconsumerecord.service;

import java.util.Map;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqconsumerecord.entity.EqConsumeRecord;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 耗材领用业务接口
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqConsumeRecordService extends IService<EqConsumeRecord> {

    /** 提交领用申请 */
    EqConsumeRecord submit(EqConsumeRecord record, LoginUser user);

    /** 发放：扣减耗材库存 */
    void issue(String id, LoginUser user);

    /** 驳回 */
    void reject(String id, String remark, LoginUser user);

    /** 退回已发放的耗材：回补库存 */
    void returnBack(String id, LoginUser user);

    /** 状态计数 */
    Map<String, Integer> statusCount(String createBy, String applicantId);
}
