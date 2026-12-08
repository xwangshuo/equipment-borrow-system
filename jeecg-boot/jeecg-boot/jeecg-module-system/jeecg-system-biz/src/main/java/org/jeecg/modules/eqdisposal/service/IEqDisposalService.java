package org.jeecg.modules.eqdisposal.service;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqdisposal.entity.EqDisposal;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 资产报废业务接口
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqDisposalService extends IService<EqDisposal> {

    /** 提交报废申请 */
    EqDisposal submit(EqDisposal disposal, LoginUser user);

    /** 技术鉴定：pass=true 批准，false 驳回 */
    void appraise(String id, boolean pass, String remark, LoginUser user);

    /** 处置：扣减设备总量并落报废状态 */
    void dispose(String id, LoginUser user);
}
