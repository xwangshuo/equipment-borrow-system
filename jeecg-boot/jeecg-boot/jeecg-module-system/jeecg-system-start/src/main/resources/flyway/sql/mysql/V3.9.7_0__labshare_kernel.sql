-- LabShare 资产域内核表：库存凭证、状态日志、业务审计、幂等键、审批流水、时间账
-- 说明：只新增表，不改现有 eq_* 表；应用启动时由 Flyway 执行。

CREATE TABLE IF NOT EXISTS `eq_stock_ledger` (
  `id` bigint NOT NULL COMMENT '主键',
  `equipment_id` varchar(36) NOT NULL COMMENT '设备ID',
  `movement_type` varchar(24) NOT NULL COMMENT 'INIT/BORROW_OUT/RETURN/REPAIR_OUT/REPAIR_IN/DISPOSAL/STOCK_GAIN/STOCK_LOSS/ADJUST',
  `ref_type` varchar(24) NOT NULL COMMENT 'APPLY/REPAIR/DISPOSAL/STOCKTAKE/TRANSFER',
  `ref_id` varchar(36) NOT NULL COMMENT '业务单据ID',
  `total_delta` int NOT NULL DEFAULT '0' COMMENT '总量变化',
  `available_delta` int NOT NULL DEFAULT '0' COMMENT '可借量变化',
  `before_total` int NOT NULL COMMENT '变更前总量',
  `after_total` int NOT NULL COMMENT '变更后总量',
  `before_available` int NOT NULL COMMENT '变更前可借量',
  `after_available` int NOT NULL COMMENT '变更后可借量',
  `operator_id` varchar(36) DEFAULT NULL COMMENT '操作人ID',
  `trace_id` varchar(64) DEFAULT NULL COMMENT '链路ID',
  `occurred_at` datetime(3) NOT NULL COMMENT '发生时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ledger_ref` (`ref_type`,`ref_id`,`movement_type`,`equipment_id`),
  KEY `idx_ledger_eq_time` (`equipment_id`,`occurred_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备库存凭证（只追加）';

CREATE TABLE IF NOT EXISTS `eq_state_log` (
  `id` bigint NOT NULL COMMENT '主键',
  `entity_type` varchar(32) NOT NULL COMMENT 'APPLY/BOOKING/DISPOSAL/STOCKTAKE/TRANSFER/REPAIR',
  `entity_id` varchar(36) NOT NULL COMMENT '实体ID',
  `from_state` varchar(16) NOT NULL COMMENT '变更前状态',
  `event` varchar(24) NOT NULL COMMENT '事件',
  `to_state` varchar(16) NOT NULL COMMENT '变更后状态',
  `actor_id` varchar(36) DEFAULT NULL COMMENT '操作人ID',
  `trace_id` varchar(64) DEFAULT NULL COMMENT '链路ID',
  `created_at` datetime(3) NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_state_entity` (`entity_type`,`entity_id`,`created_at`),
  KEY `idx_state_trace` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='状态转换日志（只追加）';

CREATE TABLE IF NOT EXISTS `eq_audit_log` (
  `id` bigint NOT NULL COMMENT '主键',
  `trace_id` varchar(64) DEFAULT NULL COMMENT '链路ID',
  `actor_id` varchar(36) DEFAULT NULL COMMENT '操作人ID',
  `actor_role` varchar(128) DEFAULT NULL COMMENT '操作人角色',
  `action` varchar(64) NOT NULL COMMENT '动作',
  `resource_type` varchar(32) NOT NULL COMMENT '资源类型',
  `resource_id` varchar(36) NOT NULL COMMENT '资源ID',
  `before_json` json DEFAULT NULL COMMENT '变更前',
  `after_json` json DEFAULT NULL COMMENT '变更后',
  `ip` varchar(45) DEFAULT NULL COMMENT '来源IP',
  `created_at` datetime(3) NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_audit_resource` (`resource_type`,`resource_id`,`created_at`),
  KEY `idx_audit_actor` (`actor_id`,`created_at`),
  KEY `idx_audit_trace` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业务审计日志（只追加）';

CREATE TABLE IF NOT EXISTS `eq_idempotency` (
  `idempotency_key` varchar(160) NOT NULL COMMENT '幂等键（含用户与接口前缀）',
  `request_hash` char(64) NOT NULL COMMENT '请求体SHA-256',
  `response_json` json DEFAULT NULL COMMENT '成功响应',
  `status` varchar(12) NOT NULL COMMENT 'IN_PROGRESS/DONE',
  `expires_at` datetime(3) NOT NULL COMMENT '过期时间',
  `created_at` datetime(3) NOT NULL COMMENT '创建时间',
  `updated_at` datetime(3) NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`idempotency_key`),
  KEY `idx_idem_expire` (`status`,`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接口幂等键';

CREATE TABLE IF NOT EXISTS `eq_apply_approval` (
  `id` bigint NOT NULL COMMENT '主键',
  `apply_id` varchar(36) NOT NULL COMMENT '借用申请ID',
  `step` tinyint NOT NULL COMMENT '1一级/2二级/3特批',
  `approver_id` varchar(36) DEFAULT NULL COMMENT '审批人ID',
  `approver_name` varchar(50) DEFAULT NULL COMMENT '审批人姓名',
  `decision` varchar(16) NOT NULL COMMENT 'APPROVE/REJECT',
  `remark` varchar(1000) DEFAULT NULL COMMENT '审批意见',
  `decided_at` datetime(3) NOT NULL COMMENT '审批时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_apply_step` (`apply_id`,`step`),
  KEY `idx_apply_approval` (`apply_id`,`decided_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='借用审批流水（一次审批一行）';

CREATE TABLE IF NOT EXISTS `eq_reservation` (
  `id` varchar(36) NOT NULL COMMENT '主键',
  `resource_type` varchar(16) NOT NULL COMMENT 'ROOM/DEVICE',
  `resource_id` varchar(36) NOT NULL COMMENT '资源ID',
  `booking_id` varchar(36) DEFAULT NULL COMMENT '业务单据ID（唯一）',
  `start_time` datetime(3) NOT NULL COMMENT '占用开始',
  `end_time` datetime(3) NOT NULL COMMENT '占用结束',
  `qty` int NOT NULL DEFAULT '1' COMMENT '占用数量',
  `state` varchar(16) NOT NULL COMMENT 'HELD/CONFIRMED/ACTIVE/RELEASED',
  `create_time` datetime(3) NOT NULL COMMENT '创建时间',
  `update_time` datetime(3) DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_booking` (`booking_id`),
  KEY `idx_reservation_window` (`resource_type`,`resource_id`,`state`,`start_time`,`end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='时间账（资源时间轴占位）';

-- 历史预约回填：只回填仍占位的状态，已结束的不进入时间账
INSERT IGNORE INTO `eq_reservation`
  (`id`, `resource_type`, `resource_id`, `booking_id`, `start_time`, `end_time`, `qty`, `state`, `create_time`, `update_time`)
SELECT REPLACE(UUID(), '-', ''), 'ROOM', b.`room_id`, b.`id`, b.`start_time`, b.`end_time`, 1,
       CASE b.`status` WHEN '0' THEN 'HELD' WHEN '1' THEN 'CONFIRMED' WHEN '3' THEN 'ACTIVE' ELSE 'RELEASED' END,
       COALESCE(b.`create_time`, NOW(3)), b.`update_time`
FROM `eq_booking` b
WHERE b.`del_flag` = 0 AND b.`status` IN ('0','1','3');

-- 设备借用回填：已通过/已借出/已超期/待二级审批才占用容量，待一级审批不占
INSERT IGNORE INTO `eq_reservation`
  (`id`, `resource_type`, `resource_id`, `booking_id`, `start_time`, `end_time`, `qty`, `state`, `create_time`, `update_time`)
SELECT REPLACE(UUID(), '-', ''), 'EQUIPMENT', a.`equipment_id`, a.`id`, a.`start_time`, a.`end_time`, GREATEST(IFNULL(a.`num`, 1), 1),
       CASE a.`status` WHEN '3' THEN 'ACTIVE' WHEN '5' THEN 'ACTIVE' ELSE 'CONFIRMED' END,
       COALESCE(a.`create_time`, NOW(3)), a.`update_time`
FROM `eq_apply` a
WHERE a.`del_flag` = 0 AND a.`status` IN ('1','3','5','6');

CREATE TABLE IF NOT EXISTS `eq_domain_event` (
  `id` varchar(36) NOT NULL COMMENT '主键',
  `event_type` varchar(64) NOT NULL COMMENT '事件类型',
  `aggregate_type` varchar(32) NOT NULL COMMENT '聚合类型',
  `aggregate_id` varchar(36) NOT NULL COMMENT '聚合ID',
  `payload_json` json NOT NULL COMMENT '事件负载',
  `status` varchar(12) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SENDING/PUBLISHED/FAILED',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT '重试次数',
  `next_retry_at` datetime(3) DEFAULT NULL COMMENT '下次重试时间',
  `created_at` datetime(3) NOT NULL COMMENT '创建时间',
  `updated_at` datetime(3) DEFAULT NULL COMMENT '状态更新时间',
  `published_at` datetime(3) DEFAULT NULL COMMENT '投递时间',
  `last_error` varchar(500) DEFAULT NULL COMMENT '最后一次错误',
  PRIMARY KEY (`id`),
  KEY `idx_event_pending` (`status`,`next_retry_at`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='发件箱（事务内写事件，异步投递）';
