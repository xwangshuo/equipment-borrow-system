package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.eqkernel.service.EqStateMachine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EqStateMachineTest {

    @Test
    @DisplayName("合法迁移通过，含续借这类同状态事件")
    void allowsLegalTransitions() {
        assertDoesNotThrow(() -> EqStateMachine.assertTransition("APPLY", "APPROVE", "0", "1"));
        assertDoesNotThrow(() -> EqStateMachine.assertTransition("APPLY", "RENEW", "1", "1"));
        assertDoesNotThrow(() -> EqStateMachine.assertTransition("REPAIR", "REGISTER", "", "0"));
        assertDoesNotThrow(() -> EqStateMachine.assertTransition("DISPOSAL", "DISPOSE", "1", "3"));
    }

    @Test
    @DisplayName("倒流/跨状态迁移被拒绝")
    void rejectsIllegalTransitions() {
        assertThrows(JeecgBootException.class,
                () -> EqStateMachine.assertTransition("APPLY", "LEND", "4", "3"));
        assertThrows(JeecgBootException.class,
                () -> EqStateMachine.assertTransition("BOOKING", "CHECKIN", "4", "3"));
        assertThrows(JeecgBootException.class,
                () -> EqStateMachine.assertTransition("UNKNOWN", "X", "0", "1"));
    }
}
