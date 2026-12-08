package org.jeecg.modules.eqcommon.constant;

/**
 * 场地预约状态。0 待审核、1 已通过、2 已驳回、3 使用中、4 已完成、5 已取消、6 已爽约。
 */
public final class EqBookingStatus {

    public static final String PENDING = "0";
    public static final String APPROVED = "1";
    public static final String REJECTED = "2";
    public static final String IN_USE = "3";
    public static final String FINISHED = "4";
    public static final String CANCELED = "5";
    public static final String NO_SHOW = "6";

    private EqBookingStatus() {
    }
}
