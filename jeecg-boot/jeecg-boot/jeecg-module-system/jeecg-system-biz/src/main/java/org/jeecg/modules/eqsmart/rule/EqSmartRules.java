package org.jeecg.modules.eqsmart.rule;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.regex.Pattern;

/**
 * 智配方案纯业务规则：与框架/数据库解耦，便于单元测试直接验证口径。
 * 口径来源：LabShare v2.0 升级蓝图 2.2。
 */
public final class EqSmartRules {

    private static final Pattern HHMM = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    private EqSmartRules() {
    }

    /** HH:mm 转当日分钟数；非法格式返回 -1 */
    public static int toMinute(String hhmm) {
        if (hhmm == null || !HHMM.matcher(hhmm.trim()).matches()) {
            return -1;
        }
        String[] parts = hhmm.trim().split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    /** 预约区间与开放区间在当日的重叠分钟数 */
    public static long overlapMinutes(Date start, Date end, int openStartMin, int openEndMin) {
        if (start == null || end == null || openStartMin < 0 || openEndMin <= openStartMin) {
            return 0;
        }
        LocalDateTime s = LocalDateTime.ofInstant(start.toInstant(), ZoneId.systemDefault());
        LocalDateTime e = LocalDateTime.ofInstant(end.toInstant(), ZoneId.systemDefault());
        int sMin = s.getHour() * 60 + s.getMinute();
        int eMin = e.getHour() * 60 + e.getMinute();
        int lo = Math.max(sMin, openStartMin);
        int hi = Math.min(eMin, openEndMin);
        return Math.max(0, hi - lo);
    }

    /** 利用率 = 重叠分钟 ÷ 开放总分钟 × 100，四舍五入、封顶 100 */
    public static int utilization(long overlapMin, int openTotalMin) {
        if (openTotalMin <= 0) {
            return 0;
        }
        int rate = (int) Math.round(overlapMin * 100.0 / openTotalMin);
        return Math.min(100, Math.max(0, rate));
    }

    /** 两个时间段是否重叠：[start1,end1) 与 [start2,end2) 相交 */
    public static boolean overlaps(LocalDateTime start1, LocalDateTime end1, LocalDateTime start2, LocalDateTime end2) {
        if (start1 == null || end1 == null || start2 == null || end2 == null) {
            return false;
        }
        return start1.isBefore(end2) && end1.isAfter(start2);
    }
}
