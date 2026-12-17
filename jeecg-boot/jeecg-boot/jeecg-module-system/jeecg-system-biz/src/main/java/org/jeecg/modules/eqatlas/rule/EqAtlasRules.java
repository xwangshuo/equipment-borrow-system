package org.jeecg.modules.eqatlas.rule;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 资源智图纯业务规则：与框架/数据库解耦，便于单元测试直接验证口径。
 * 口径来源：LabShare v2.0 升级蓝图 1.2。
 */
public final class EqAtlasRules {

    /** 房间编号样式：A301、B203、305、101 */
    private static final Pattern ROOM_TOKEN = Pattern.compile("[A-Za-z]\\d{2,3}|\\d{3}");
    private static final Pattern HHMM = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    private EqAtlasRules() {
    }

    /**
     * 从场地名称/编号中提取可用于位置匹配的编号（A301、B203、305、101），大写去重。
     */
    public static List<String> roomTokens(String roomName, String roomCode) {
        Set<String> tokens = new LinkedHashSet<>();
        for (String src : new String[]{roomName, roomCode}) {
            if (src == null || src.isEmpty()) {
                continue;
            }
            Matcher matcher = ROOM_TOKEN.matcher(src);
            while (matcher.find()) {
                tokens.add(matcher.group().toUpperCase());
            }
        }
        return new ArrayList<>(tokens);
    }

    /** 设备存放位置与房间编号不区分大小写包含匹配 */
    public static boolean locationMatches(String location, List<String> tokens) {
        if (location == null || tokens == null || tokens.isEmpty()) {
            return false;
        }
        String loc = location.toUpperCase();
        for (String token : tokens) {
            if (loc.contains(token)) {
                return true;
            }
        }
        return false;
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

    /** Date -> yyyy-MM-dd HH:mm:ss */
    public static String formatDateTime(Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    /** Date -> HH:mm */
    public static String formatTime(Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("HH:mm").format(date);
    }
}
