package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.jeecg.modules.eqkernel.entity.EqDomainEvent;
import org.jeecg.modules.eqkernel.mapper.EqDomainEventMapper;
import org.jeecg.modules.eqkernel.service.EqOutboxService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

class EqOutboxServiceTest {

    private EqOutboxService service;
    private EqDomainEventMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = mock(EqDomainEventMapper.class);
        service = new EqOutboxService();
        ReflectionTestUtils.setField(service, "eventMapper", mapper);
        ReflectionTestUtils.setField(service, "objectMapper", new ObjectMapper());
    }

    @Test
    @DisplayName("通知事件以 PENDING 写入发件箱，负载带接收人与标题")
    void publishesPendingNotice() {
        service.publishNotice("a1", "u1", "标题", "内容", "H01");

        ArgumentCaptor<EqDomainEvent> captor = ArgumentCaptor.forClass(EqDomainEvent.class);
        verify(mapper).insert(captor.capture());
        EqDomainEvent event = captor.getValue();
        assertEquals("NOTICE", event.getEventType());
        assertEquals("PENDING", event.getStatus());
        assertEquals("a1", event.getAggregateId());
        assertTrue(event.getPayloadJson().contains("\"userId\":\"u1\""));
        assertTrue(event.getPayloadJson().contains("\"title\":\"标题\""));
    }
}
