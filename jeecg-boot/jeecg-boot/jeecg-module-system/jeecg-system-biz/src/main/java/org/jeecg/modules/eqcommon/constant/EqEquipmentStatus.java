package org.jeecg.modules.eqcommon.constant;

/**
 * 设备台账状态。1 正常、2 维修中、3 停用、4 报废。
 */
public final class EqEquipmentStatus {

    public static final String NORMAL = "1";
    public static final String REPAIRING = "2";
    public static final String DISABLED = "3";
    public static final String SCRAPPED = "4";

    /** 状态是否在合法字典范围内 */
    public static boolean isValid(String status) {
        return NORMAL.equals(status) || REPAIRING.equals(status)
                || DISABLED.equals(status) || SCRAPPED.equals(status);
    }

    private EqEquipmentStatus() {
    }
}
