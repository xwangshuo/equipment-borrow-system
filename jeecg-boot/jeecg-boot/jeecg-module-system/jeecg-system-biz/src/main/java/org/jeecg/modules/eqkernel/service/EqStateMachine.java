package org.jeecg.modules.eqkernel.service;

import java.util.Map;
import java.util.Set;

import org.jeecg.common.exception.JeecgBootException;

/**
 * 资产域状态机：状态日志写入前统一校验 from -> to，避免“CAS 写成功但迁移非法”。
 * 状态编码与各模块既有常量保持一致，不改变数据库口径。
 */
public final class EqStateMachine {

    private static final Map<String, Set<String>> TRANSITIONS = Map.ofEntries(
            Map.entry("APPLY:", Set.of("0")),
            Map.entry("APPLY:0", Set.of("1", "6", "2", "4")),
            Map.entry("APPLY:6", Set.of("1", "2", "4")),
            Map.entry("APPLY:1", Set.of("3", "4")),
            Map.entry("APPLY:3", Set.of("4", "5")),
            Map.entry("APPLY:5", Set.of("4")),
            Map.entry("BOOKING:0", Set.of("1", "2", "5")),
            Map.entry("BOOKING:1", Set.of("3", "5", "6")),
            Map.entry("BOOKING:3", Set.of("4")),
            Map.entry("DISPOSAL:0", Set.of("1", "2")),
            Map.entry("DISPOSAL:1", Set.of("3")),
            Map.entry("STOCKTAKE:0", Set.of("1")),
            Map.entry("TRANSFER:0", Set.of("1", "2")),
            Map.entry("TRANSFER:1", Set.of("3")),
            Map.entry("REPAIR:", Set.of("0")),
            Map.entry("REPAIR:0", Set.of("1")),
            Map.entry("REPAIR:1", Set.of("2"))
    );

    private static final Set<String> SAME_STATE_EVENTS = Set.of("RENEW");

    private EqStateMachine() {
    }

    public static void assertTransition(String entityType, String event, String fromState, String toState) {
        String from = fromState == null ? "" : fromState;
        if (from.equals(toState) && SAME_STATE_EVENTS.contains(event)) {
            return;
        }
        Set<String> allowed = TRANSITIONS.get(entityType + ":" + from);
        if (allowed == null || !allowed.contains(toState)) {
            throw new JeecgBootException("非法状态迁移：" + entityType + " " + from + " -> " + toState + " (" + event + ")");
        }
    }
}
