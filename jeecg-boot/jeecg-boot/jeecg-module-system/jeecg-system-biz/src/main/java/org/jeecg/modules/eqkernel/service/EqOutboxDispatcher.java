package org.jeecg.modules.eqkernel.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.jeecg.modules.eqkernel.entity.EqDomainEvent;
import org.jeecg.modules.eqnotice.entity.EqNotice;
import org.jeecg.modules.eqnotice.mapper.EqNoticeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * 发件箱投递器：先抢单再执行，失败指数退避；通知以事件ID作主键保证重试不重复。
 */
@Slf4j
@Component
public class EqOutboxDispatcher {

    @Autowired
    private EqOutboxService outboxService;
    @Autowired
    private EqNoticeMapper noticeMapper;
    @Autowired
    private ObjectMapper objectMapper;

    @Scheduled(initialDelayString = "${labshare.outbox.initial-delay-ms:15000}",
            fixedDelayString = "${labshare.outbox.dispatch-ms:10000}")
    public void dispatch() {
        outboxService.recoverStale();
        List<EqDomainEvent> events = outboxService.due(20);
        for (EqDomainEvent event : events) {
            if (!outboxService.claim(event.getId())) {
                continue;
            }
            try {
                handle(event);
                outboxService.published(event.getId());
            } catch (Exception e) {
                log.warn("[发件箱] 投递失败 eventId={} type={} error={}", event.getId(), event.getEventType(), e.getMessage());
                outboxService.retry(event, e.getMessage());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void handle(EqDomainEvent event) throws Exception {
        if (!EqOutboxService.EVENT_NOTICE.equals(event.getEventType())) {
            throw new IllegalStateException("未注册的事件类型: " + event.getEventType());
        }
        Map<String, Object> payload = objectMapper.readValue(event.getPayloadJson(), Map.class);
        EqNotice notice = new EqNotice();
        notice.setId(event.getId());
        notice.setApplyId(string(payload.get("applyId")));
        notice.setUserId(string(payload.get("userId")));
        notice.setTitle(string(payload.get("title")));
        notice.setContent(string(payload.get("content")));
        notice.setIsRead("0");
        notice.setCreateBy("system");
        notice.setCreateTime(new Date());
        notice.setSysOrgCode(string(payload.get("orgCode")));
        notice.setDelFlag(0);
        try {
            noticeMapper.insert(notice);
        } catch (DuplicateKeyException ignored) {
            // 上一次已插入但未标记 PUBLISHED，重试视为成功
        }
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
