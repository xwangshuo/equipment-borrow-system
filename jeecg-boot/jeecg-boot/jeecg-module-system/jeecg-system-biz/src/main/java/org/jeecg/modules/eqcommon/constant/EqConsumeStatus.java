package org.jeecg.modules.eqcommon.constant;

/**
 * 耗材领用状态。0 待发放、1 已发放、2 已驳回、3 已退回。
 */
public final class EqConsumeStatus {

    public static final String PENDING = "0";
    public static final String ISSUED = "1";
    public static final String REJECTED = "2";
    public static final String RETURNED = "3";

    private EqConsumeStatus() {
    }
}
