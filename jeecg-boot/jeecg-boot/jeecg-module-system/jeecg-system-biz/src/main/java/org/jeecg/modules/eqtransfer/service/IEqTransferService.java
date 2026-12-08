package org.jeecg.modules.eqtransfer.service;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqtransfer.entity.EqTransfer;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 资产调拨业务接口
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqTransferService extends IService<EqTransfer> {

    /** 提交调拨申请 */
    EqTransfer submit(EqTransfer transfer, LoginUser user);

    /** 审批：pass=true 通过 */
    void approve(String id, boolean pass, String remark, LoginUser user);

    /** 经办完成：落设备位置 */
    void finish(String id, LoginUser user);
}
