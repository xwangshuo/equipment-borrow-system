package org.jeecg.modules.eqkernel.service;

import java.util.Date;

import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqkernel.entity.EqStateLog;
import org.jeecg.modules.eqkernel.mapper.EqStateLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 状态日志统一入口。每次状态 CAS 成功后必须调用，日志写失败随业务事务一起回滚。
 */
@Service
public class EqStateLogService {

    @Autowired
    private EqStateLogMapper stateLogMapper;

    public void record(String entityType, String entityId, String fromState, String event,
                       String toState, LoginUser actor, String traceId) {
        EqStateMachine.assertTransition(entityType, event, fromState, toState);
        EqStateLog log = new EqStateLog()
                .setEntityType(entityType)
                .setEntityId(entityId)
                .setFromState(fromState == null ? "" : fromState)
                .setEvent(event)
                .setToState(toState)
                .setActorId(actor == null ? null : actor.getId())
                .setTraceId(traceId)
                .setCreatedAt(new Date());
        stateLogMapper.insert(log);
    }
}
