package org.jeecg.modules.eqrepair.service;

import java.math.BigDecimal;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqrepair.entity.EqRepair;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: eq_repair
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V1.2
 */
public interface IEqRepairService extends IService<EqRepair> {

    /**
     * 维修建档：校验设备并统一落“待维修(0)”，同时把正常设备置为“维修中”，维修期间不可借出。
     */
    EqRepair register(EqRepair repair, LoginUser user);

    /**
     * 接单派单：只给待维修(0)的单写维修人，返回 false 表示状态已变更。
     */
    boolean assignHandler(String id, String handler, LoginUser user);

    /**
     * 登记完工：只有待维修(0)的单可以推进到已完工待验收(1)。
     */
    void finish(String id, BigDecimal cost, String handler, LoginUser user);

    /**
     * 删除维修单：只有未完工的单可删，删除后按需把设备恢复为正常，避免设备卡在“维修中”。
     */
    void deleteRepair(String id, LoginUser user);

    /**
     * 批量删除维修单：先全量校验再统一删除，保证要么全删要么全不删。
     */
    void deleteRepairs(java.util.List<String> ids, LoginUser user);

    /**
     * 维修验收（维修验收员）：状态置为已验收，并在设备没有其他未验收维修单时恢复为正常。
     */
    void accept(String id, LoginUser user);

}
