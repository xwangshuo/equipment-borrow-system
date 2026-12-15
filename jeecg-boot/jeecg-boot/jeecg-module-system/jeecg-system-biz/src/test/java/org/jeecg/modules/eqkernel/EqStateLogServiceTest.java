package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqkernel.entity.EqStateLog;
import org.jeecg.modules.eqkernel.mapper.EqStateLogMapper;
import org.jeecg.modules.eqkernel.service.EqStateLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EqStateLogServiceTest {

    private EqStateLogService service;
    private EqStateLogMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = mock(EqStateLogMapper.class);
        service = new EqStateLogService();
        ReflectionTestUtils.setField(service, "stateLogMapper", mapper);
    }

    @Test
    @DisplayName("合法状态迁移写入日志")
    void writesLegalTransition() {
        service.record("APPLY", "a1", "0", "APPROVE", "1", user(), "t1");
        verify(mapper).insert(any(EqStateLog.class));
    }

    @Test
    @DisplayName("非法状态迁移在写日志前被拒绝")
    void rejectsIllegalTransition() {
        assertThrows(JeecgBootException.class,
                () -> service.record("APPLY", "a1", "4", "LEND", "3", user(), "t1"));
        verify(mapper, never()).insert(any(EqStateLog.class));
    }

    private LoginUser user() {
        LoginUser user = new LoginUser();
        user.setId("u1");
        return user;
    }
}
