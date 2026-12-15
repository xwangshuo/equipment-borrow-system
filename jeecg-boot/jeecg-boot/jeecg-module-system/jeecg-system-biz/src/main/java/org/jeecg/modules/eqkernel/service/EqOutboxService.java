package org.jeecg.modules.eqkernel.service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jeecg.modules.eqkernel.entity.EqDomainEvent;
import org.jeecg.modules.eqkernel.mapper.EqDomainEventMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 发件箱写入与状态迁移。业务代码只调用 publish，不直接发通知。
 */
@Service
public class EqOutboxService {

    public static final String EVENT_NOTICE = "NOTICE";

    @Autowired
    private EqDomainEventMapper eventMapper;
    @Autowired
    private ObjectMapper objectMapper;

    public void publish(String eventType, String aggregateType, String aggregateId, Map<String, Object> payload) {
        EqDomainEvent event = new EqDomainEvent()
                .setEventType(eventType)
                .setAggregateType(aggregateType)
                .setAggregateId(aggregateId)
                .setPayloadJson(toJson(payload))
                .setStatus("PENDING")
                .setRetryCount(0)
                .setCreatedAt(new Date())
                .setUpdatedAt(new Date());
        eventMapper.insert(event);
    }

    public void publishNotice(String applyId, String userId, String title, String content, String orgCode) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applyId", applyId);
        payload.put("userId", userId);
        payload.put("title", title);
        payload.put("content", content);
        payload.put("orgCode", orgCode);
        publish(EVENT_NOTICE, "NOTICE", applyId, payload);
    }

    public List<EqDomainEvent> due(int limit) {
        return eventMapper.selectDue(limit);
    }

    public int recoverStale() {
        return eventMapper.recoverStale();
    }

    public boolean claim(String id) {
        return eventMapper.claim(id) == 1;
    }

    public void published(String id) {
        eventMapper.markPublished(id);
    }

    public void retry(EqDomainEvent event, String error) {
        int retryCount = event.getRetryCount() == null ? 0 : event.getRetryCount();
        if (retryCount + 1 >= 5) {
            eventMapper.markFailed(event.getId(), truncate(error));
            return;
        }
        long delaySeconds = Math.min(300L, 1L << Math.min(retryCount + 1, 8));
        eventMapper.markRetry(event.getId(), new Date(System.currentTimeMillis() + delaySeconds * 1000), truncate(error));
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("发件箱事件序列化失败", e);
        }
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 500 ? value : value.substring(0, 500);
    }
}
