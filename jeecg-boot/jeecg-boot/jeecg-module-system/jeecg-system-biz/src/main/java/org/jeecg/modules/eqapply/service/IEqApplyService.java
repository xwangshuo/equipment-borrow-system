package org.jeecg.modules.eqapply.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqapply.entity.EqApply;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 设备借用申请业务接口
 * @Author: jeecg-boot
 * @Date:   2026-12-04
 * @Version: V3.0
 */
public interface IEqApplyService extends IService<EqApply> {

    /** 提交申请：补申请人、单号、状态，校验数量、库存容量与时段冲突 */
    EqApply submit(EqApply apply, LoginUser user);

    /** 编辑申请：复用提交校验；二级审批阶段只允许改用途 */
    EqApply edit(EqApply apply, LoginUser user, boolean canManageAll);

    /**
     * Excel 导入前处理：逐条按提交口径校验并重写受控字段（状态固定待审批、申请人取当前登录人），
     * 任一行不合规则整批失败，避免导入绕过审批状态机与库存校验。
     */
    void prepareImport(List<EqApply> list, LoginUser user);

    /** 审批：second=false 为一级审批，true 为二级审批；special=true 表示分管校领导特批，落审批类型标记 */
    void approve(String id, boolean pass, String remark, LoginUser user, boolean second, boolean special);

    /** 登记借出 */
    void lend(String id, LoginUser user);

    /** 登记归还 */
    void returnBack(String id, String damageDesc, LoginUser user);

    /** 申请人取消 */
    void cancel(String id, LoginUser user);

    /** 续借到新的结束时间 */
    void renew(String id, Date newEndTime, LoginUser user);

    /** 代录审批意见，不改变申请状态（审批秘书） */
    void recordRemark(String id, String remark, LoginUser user);

    /** 扫描超期申请并生成通知，返回本次新标记超期的条数 */
    int markOverdue();

    /**
     * 到期前提醒：扫描「已借出」且 24 小时内到期的申请，给申请人发提醒通知。
     * 同一条单在同一个结束时间只发一次；续借改了结束时间后会重新提醒。
     *
     * @return 本次新生成的提醒条数
     */
    int remindDueSoon();

    /**
     * 即将到期列表（已借出、结束时间在 hours 小时内），按结束时间升序。
     * createBy / applicantId 为空表示看全量；orgPrefix 为院系编码前缀（本院系范围），
     * 空字符串表示仅本人。三者与列表数据范围口径一致。
     */
    List<EqApply> listDueSoon(int hours, int limit, String createBy, String applicantId, String orgPrefix);

    /** 按状态聚合数量；createBy/applicantId 为空表示看全量，orgPrefix 规则同上 */
    Map<String, Integer> statusCount(String createBy, String applicantId, String orgPrefix);

    /** 设备当前在借台数（已借出、已超期） */
    int countOnLoan(String equipmentId);

    /** 设备尚未结束的单据数（待审批、已通过、已借出、已超期、待二级审批） */
    int countActiveByEquipment(String equipmentId);

    /** 设备尚未结束的单号，删除拦截时提示用 */
    List<String> activeApplyNos(String equipmentId);

}
