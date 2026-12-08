package org.jeecg.modules.eqcommon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

import org.jeecg.modules.eqcommon.rule.EqBizRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 纯规则单测：不启动 Spring，不连数据库。
 */
class EqBizRulesTest {

    private static Date at(int day, int hour, int minute) {
        return Date.from(LocalDateTime.of(2026, 12, day, hour, minute)
                .atZone(ZoneId.systemDefault()).toInstant());
    }

    @Test
    @DisplayName("场地预约 12 小时整可以通过，12 小时 30 分必须被拦截")
    void bookingDurationBoundary() {
        Date start = at(10, 8, 0);
        assertTrue(EqBizRules.withinHours(start, at(10, 20, 0), 12));
        assertFalse(EqBizRules.withinHours(start, at(10, 20, 30), 12),
                "12 小时 30 分不能因为 toHours() 截断而被当成 12 小时");
        assertFalse(EqBizRules.withinHours(start, at(10, 20, 1), 12));
        assertFalse(EqBizRules.withinHours(null, at(10, 20, 0), 12));
        assertFalse(EqBizRules.withinHours(at(10, 20, 0), start, 12), "结束早于开始应判为不合法");
    }

    @Test
    @DisplayName("报废可处置数 = 总量 - 在借，且不为负")
    void disposalDisposable() {
        assertEquals(2, EqBizRules.disposable(10, 8), "10 台在借 8 台时只能报废 2 台");
        assertEquals(10, EqBizRules.disposable(10, 0));
        assertEquals(0, EqBizRules.disposable(5, 8), "在借超过总量时不允许再报废");
    }

    @Test
    @DisplayName("续借规则：任一角色允许即可，全部禁止才拒绝")
    void renewRule() {
        assertTrue(EqBizRules.renewAllowed(Collections.emptyList()), "未配置角色规则时不额外限制");
        assertTrue(EqBizRules.renewAllowed(Arrays.asList(1, 0)));
        assertTrue(EqBizRules.renewAllowed(Arrays.asList(null, 0)), "未配置 allow_renew 的历史角色按允许处理");
        assertFalse(EqBizRules.renewAllowed(Arrays.asList(0, 0)));
    }
}
