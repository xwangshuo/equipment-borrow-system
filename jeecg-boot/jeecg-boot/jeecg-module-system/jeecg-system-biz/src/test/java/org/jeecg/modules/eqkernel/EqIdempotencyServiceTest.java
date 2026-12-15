package org.jeecg.modules.eqkernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.eqkernel.entity.EqIdempotency;
import org.jeecg.modules.eqkernel.mapper.EqIdempotencyMapper;
import org.jeecg.modules.eqkernel.service.EqIdempotencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

class EqIdempotencyServiceTest {

    private EqIdempotencyService service;
    private EqIdempotencyMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = mock(EqIdempotencyMapper.class);
        service = new EqIdempotencyService();
        ReflectionTestUtils.setField(service, "idempotencyMapper", mapper);
        ReflectionTestUtils.setField(service, "objectMapper", new ObjectMapper());
    }

    @Test
    @DisplayName("首次请求执行并缓存结果")
    void executesOnceAndCaches() {
        when(mapper.tryBegin(eq("k"), eq("h"), any(Date.class))).thenReturn(1);
        when(mapper.markDone(eq("k"), any())).thenReturn(1);
        AtomicInteger calls = new AtomicInteger();

        String result = service.execute("k", "h", () -> {
            calls.incrementAndGet();
            return "id1";
        });

        assertEquals("id1", result);
        assertEquals(1, calls.get());
        verify(mapper).markDone(eq("k"), eq("\"id1\""));
    }

    @Test
    @DisplayName("重复请求直接返回缓存，不再执行")
    void returnsCachedResult() {
        when(mapper.tryBegin(eq("k"), eq("h"), any(Date.class))).thenReturn(0);
        when(mapper.selectById("k")).thenReturn(new EqIdempotency()
                .setIdempotencyKey("k")
                .setRequestHash("h")
                .setStatus("DONE")
                .setResponseJson("\"id1\"")
                .setExpiresAt(new Date(System.currentTimeMillis() + 60_000)));
        AtomicInteger calls = new AtomicInteger();

        String result = service.execute("k", "h", () -> {
            calls.incrementAndGet();
            return "id2";
        });

        assertEquals("id1", result);
        assertEquals(0, calls.get());
    }

    @Test
    @DisplayName("同一个 key 携带不同请求体时拒绝")
    void rejectsDifferentRequestHash() {
        when(mapper.tryBegin(eq("k"), eq("h2"), any(Date.class))).thenReturn(0);
        when(mapper.selectById("k")).thenReturn(new EqIdempotency()
                .setIdempotencyKey("k")
                .setRequestHash("h1")
                .setStatus("DONE")
                .setExpiresAt(new Date(System.currentTimeMillis() + 60_000)));

        assertThrows(JeecgBootException.class, () -> service.execute("k", "h2", () -> "x"));
    }

    @Test
    @DisplayName("业务失败时释放幂等占位，允许重试")
    void releasesOnFailure() {
        when(mapper.tryBegin(eq("k"), eq("h"), any(Date.class))).thenReturn(1);

        assertThrows(IllegalStateException.class, () -> service.execute("k", "h", () -> {
            throw new IllegalStateException("boom");
        }));

        verify(mapper).release("k");
        verify(mapper, never()).markDone(eq("k"), any());
    }
}
