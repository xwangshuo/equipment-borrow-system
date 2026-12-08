package org.jeecg.modules.eqcommon.rule;

import java.util.Date;
import java.util.List;

/**
 * 与框架无关的纯业务规则，便于单元测试直接验证，也避免同一条规则在
 * Controller、Service、定时任务里各写一份、口径漂移。
 */
public final class EqBizRules {

    private EqBizRules() {
    }

    /**
     * 时段是否不超过 maxHours。
     * 直接按毫秒比较，不用 Duration.toHours()——后者会截断零头，
     * 12 小时 30 分会被当成 12 小时放过。
     */
    public static boolean withinHours(Date start, Date end, int maxHours) {
        if (start == null || end == null || maxHours <= 0) {
            return false;
        }
        long millis = end.getTime() - start.getTime();
        return millis > 0 && millis <= maxHours * 3600000L;
    }

    /** 可报废/可处置台数 = max(总量 - 在借, 0)，保证处置后总量不小于在借数 */
    public static int disposable(int total, int onLoan) {
        return Math.max(total - onLoan, 0);
    }

    /**
     * 角色规则是否允许续借：多角色时任一角色允许即允许；
     * 未配置角色规则（空列表）时不额外限制，仍由按钮权限位兜底。
     */
    public static boolean renewAllowed(List<Integer> allowFlags) {
        if (allowFlags == null || allowFlags.isEmpty()) {
            return true;
        }
        for (Integer flag : allowFlags) {
            if (flag == null || flag == 1) {
                return true;
            }
        }
        return false;
    }
}
