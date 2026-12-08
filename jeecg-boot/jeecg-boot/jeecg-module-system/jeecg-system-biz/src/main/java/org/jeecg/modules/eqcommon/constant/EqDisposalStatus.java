package org.jeecg.modules.eqcommon.constant;

/**
 * 资产报废状态。0 待鉴定、1 已批准、2 已驳回、3 已处置。
 */
public final class EqDisposalStatus {

    public static final String PENDING = "0";
    public static final String APPROVED = "1";
    public static final String REJECTED = "2";
    public static final String DISPOSED = "3";

    private EqDisposalStatus() {
    }
}
