package org.jeecg.modules.eqbooking.service;

import java.util.Map;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqbooking.entity.EqBooking;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 场地预约业务接口
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqBookingService extends IService<EqBooking> {

    /** 提交预约：校验开放时间、人数、时段冲突，冲突检测在场地行锁内完成 */
    EqBooking submit(EqBooking booking, LoginUser user);

    /** 审核：pass=true 通过，false 驳回 */
    void approve(String id, boolean pass, String remark, LoginUser user);

    /** 签到：已通过 -> 使用中 */
    void checkin(String id, LoginUser user, boolean canManageAll);

    /** 结束使用：使用中 -> 已完成 */
    void finish(String id, LoginUser user, boolean canManageAll);

    /** 取消：待审核/已通过 -> 已取消 */
    void cancel(String id, LoginUser user, boolean canManageAll);

    /** 状态计数，口径与列表数据范围一致 */
    Map<String, Integer> statusCount(String createBy, String applicantId);

    /** 每日扫描：已通过但未签到且已过结束时间的预约置为已爽约，返回影响行数 */
    int markNoShow();

    /** 某场地有效预约数（待审核/已通过/使用中），删除场地前校验用 */
    long countActiveByRoom(String roomId);
}
