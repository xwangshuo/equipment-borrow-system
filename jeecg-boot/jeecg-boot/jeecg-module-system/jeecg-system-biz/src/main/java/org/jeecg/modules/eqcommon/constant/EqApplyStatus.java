package org.jeecg.modules.eqcommon.constant;

/**
 * 设备借用申请状态。
 * 0 待审批、1 已通过、2 已驳回、3 已借出、4 已归还、5 已超期、6 待二级审批、7 已取消。
 */
public final class EqApplyStatus {

    public static final String PENDING = "0";
    public static final String APPROVED = "1";
    public static final String REJECTED = "2";
    public static final String LENT = "3";
    public static final String RETURNED = "4";
    public static final String OVERDUE = "5";
    public static final String SECOND = "6";
    public static final String CANCELED = "7";

    private EqApplyStatus() {
    }
}
