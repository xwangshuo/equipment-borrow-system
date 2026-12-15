package org.jeecg.modules.eqkernel.service;

import java.util.Date;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqkernel.entity.EqApplyApproval;
import org.jeecg.modules.eqkernel.mapper.EqApplyApprovalMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 审批流水入口：与状态 CAS 同事务，状态成功才留痕。
 */
@Service
public class EqApplyApprovalService {

    @Autowired
    private EqApplyApprovalMapper approvalMapper;

    public void record(String applyId, int step, LoginUser approver, String decision, String remark) {
        EqApplyApproval approval = new EqApplyApproval()
                .setApplyId(applyId)
                .setStep(step)
                .setApproverId(approver == null ? null : approver.getId())
                .setApproverName(approver == null ? null : approver.getRealname())
                .setDecision(decision)
                .setRemark(remark)
                .setDecidedAt(new Date());
        approvalMapper.insert(approval);
    }
}
