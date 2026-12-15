package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.jeecg.modules.eqkernel.entity.EqDomainEvent;
import org.jeecg.modules.eqkernel.service.EqOutboxDispatcher;
import org.jeecg.modules.eqkernel.service.EqOutboxService;
import org.jeecg.modules.eqnotice.entity.EqNotice;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

class EqOutboxDispatcherTest {

    private EqOutboxDispatcher dispatcher;
    private EqOutboxService outboxService;
    private EqNoticeMapper noticeMapper;

    @BeforeEach
    void setUp() {
        outboxService = mock(EqOutboxService.class);
        noticeMapper = mock(EqNoticeMapper.class);
        dispatcher = new EqOutboxDispatcher();
        ReflectionTestUtils.setField(dispatcher, "outboxService", outboxService);
        ReflectionTestUtils.setField(dispatcher, "noticeMapper", noticeMapper);
        ReflectionTestUtils.setField(dispatcher, "objectMapper", new ObjectMapper());
    }

    @Test
    @DisplayName("抢单成功后通知以事件ID为幂等主键，再标记已投递")
    void dispatchesNotice() {
        EqDomainEvent event = new EqDomainEvent()
                .setId("ev1")
                .setEventType("NOTICE")
                .setPayloadJson("{\"applyId\":\"a1\",\"userId\":\"u1\",\"title\":\"标题\",\"content\":\"内容\",\"orgCode\":\"H01\"}");
        when(outboxService.due(20)).thenReturn(Collections.singletonList(event));
        when(outboxService.claim("ev1")).thenReturn(true);

        dispatcher.dispatch();

        ArgumentCaptor<EqNotice> captor = ArgumentCaptor.forClass(EqNotice.class);
        verify(noticeMapper).insert(captor.capture());
        assertEquals("ev1", captor.getValue().getId());
        assertEquals("u1", captor.getValue().getUserId());
        verify(outboxService).published("ev1");
    }
}
