package org.jeecg.modules.eqkernel.service;

import java.util.Date;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqkernel.entity.EqAuditLog;
import org.jeecg.modules.eqkernel.mapper.EqAuditLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 业务审计统一入口。前后值转 JSON 后追加，便于资产纠纷时举证。
 */
@Service
public class EqAuditLogService {

    @Autowired
    private EqAuditLogMapper auditLogMapper;
    @Autowired
    private ObjectMapper objectMapper;

    public void record(LoginUser actor, String action, String resourceType, String resourceId,
                       Object before, Object after, String traceId) {
        EqAuditLog log = new EqAuditLog()
                .setTraceId(traceId)
                .setActorId(actor == null ? null : actor.getId())
                .setActorRole(actor == null ? null : actor.getRoleCode())
                .setAction(action)
                .setResourceType(resourceType)
                .setResourceId(resourceId)
                .setBeforeJson(toJson(before))
                .setAfterJson(toJson(after))
                .setCreatedAt(new Date());
        auditLogMapper.insert(log);
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("审计日志序列化失败", e);
        }
    }
}
