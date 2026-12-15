package org.jeecg.modules.eqcommon;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.shiro.subject.Subject;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.eqcommon.scope.EqDataScope;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

/**
 * 数据范围在拿不到登录人时必须 fail-closed，不能查全量。
 */
class EqDataScopeTest {

    @Test
    @DisplayName("匿名上下文追加 1=0，而不是放行全量")
    void failsClosedWhenUserMissing() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        EqDataScope.restrict(wrapper, null, false, false);
        assertTrue(wrapper.getSqlSegment().contains("1 = 0"),
                "anonymous scope should be denied, actual: " + wrapper.getSqlSegment());
    }

    @Test
    @DisplayName("导出 guard 拒绝非全量角色")
    void assertAllRejectsNonAllRole() {
        Subject subject = mock(Subject.class);
        assertThrows(JeecgBootException.class,
                () -> EqDataScope.assertAll(subject, "eq_auditor", "eq_statistician"));
    }

    @Test
    @DisplayName("导出 guard 放行显式全量角色，空 subject 仍拒绝")
    void assertAllAllowsExplicitRole() {
        assertFalse(EqDataScope.isAll(null, "eq_auditor"));
        Subject subject = mock(Subject.class);
        when(subject.hasRole("eq_auditor")).thenReturn(true);
        assertDoesNotThrow(() -> EqDataScope.assertAll(subject, "eq_auditor", "eq_statistician"));
    }
}
