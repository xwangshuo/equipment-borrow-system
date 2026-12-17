package org.jeecg.modules.eqatlas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import org.jeecg.modules.eqatlas.rule.EqAtlasRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 资源智图纯规则单测：编号提取、位置匹配、重叠分钟、利用率口径。
 */
class EqAtlasRulesTest {

    private static Date at(int day, int hour, int minute) {
        return Date.from(LocalDateTime.of(2026, 12, day, hour, minute)
                .atZone(ZoneId.systemDefault()).toInstant());
    }

    @Test
    @DisplayName("从场地名称/编号提取 A301、B203、305、101 等编号，大写去重")
    void roomTokensExtract() {
        List<String> tokens = EqAtlasRules.roomTokens("计算机实验室 A301", "CD-A301");
        assertTrue(tokens.contains("A301"));
        assertEquals(1, tokens.size());

        List<String> digits = EqAtlasRules.roomTokens("研讨室 305", "YT-305");
        assertTrue(digits.contains("305"));
    }

    @Test
    @DisplayName("位置与编号不区分大小写包含匹配，无编号不匹配")
    void locationMatchesCaseInsensitive() {
        List<String> tokens = EqAtlasRules.roomTokens("嵌入式实验室 B203", "CD-B203");
        assertTrue(EqAtlasRules.locationMatches("实验楼 b203", tokens));
        assertFalse(EqAtlasRules.locationMatches("实训楼走廊", tokens));
        assertFalse(EqAtlasRules.locationMatches(null, tokens));
    }

    @Test
    @DisplayName("重叠分钟按当日区间裁剪计算")
    void overlapMinutesClamped() {
        // 09:00-11:00 与开放 08:00-22:00 重叠 120 分钟
        long overlap = EqAtlasRules.overlapMinutes(at(17, 9, 0), at(17, 11, 0), 8 * 60, 22 * 60);
        assertEquals(120, overlap);
        // 预约超出开放时段部分不计
        long partial = EqAtlasRules.overlapMinutes(at(17, 7, 0), at(17, 9, 30), 8 * 60, 22 * 60);
        assertEquals(90, partial);
        // 开放区间非法返回 0
        assertEquals(0, EqAtlasRules.overlapMinutes(at(17, 9, 0), at(17, 11, 0), -1, 8 * 60));
    }

    @Test
    @DisplayName("利用率四舍五入、封顶 100")
    void utilizationRoundAndCap() {
        assertEquals(14, EqAtlasRules.utilization(120, 840));
        assertEquals(100, EqAtlasRules.utilization(900, 840));
        assertEquals(0, EqAtlasRules.utilization(10, 0));
    }
}
