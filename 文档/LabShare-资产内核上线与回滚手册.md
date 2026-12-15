# LabShare 资产内核上线与回滚手册

> 适用版本：`V3.9.7_0__labshare_kernel.sql` 及配套 `eqkernel` 代码
> 目标：把“库存凭证、时间账、状态日志、业务审计、幂等、发件箱、审批流水”安全上线，出问题可回滚。

## 1. 变更边界

本次只新增 7 张表，不改现有 `eq_*` 表结构：

| 表 | 作用 | 写入方 |
|---|---|---|
| `eq_stock_ledger` | 设备实物账，只追加 | 借出/归还/报废/盘点/维修/设备编辑 |
| `eq_reservation` | 房间与设备时间账 | 预约、借用状态变化 |
| `eq_state_log` | 状态迁移日志 | 状态机统一入口 |
| `eq_audit_log` | 业务审计 | 核心资产命令 |
| `eq_idempotency` | 接口幂等 | 借用、预约提交 |
| `eq_domain_event` | 发件箱 | 通知事件异步投递 |
| `eq_apply_approval` | 审批流水 | 借用审批 |

旧代码不读这些表，理论上可与新表共存；但旧代码启动时 Flyway 可能因“本地不存在的已应用迁移”报错，回滚必须按第 5 节处理。

## 2. 上线前检查

1. 备份数据库：`mysqldump -uroot -p jeecg-boot > jeecg-boot_before_kernel.sql`。
2. 确认 Flyway 最新历史为 `3.9.6.1`，且 `V3.9.7_0` 尚未记录：
   ```sql
   SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 5;
   ```
3. 确认 `eq_equipment`、`eq_apply`、`eq_booking` 三张表存在；本迁移的历史回填依赖它们。
4. 记录当前库存基线：
   ```sql
   SELECT COUNT(*) AS equipment_count, SUM(total_num) AS total, SUM(available_num) AS available FROM eq_equipment WHERE del_flag = 0;
   ```

## 3. 部署步骤

1. 选择低峰维护窗口，停止旧服务，避免旧代码与新代码同时写库存。
2. 部署新包并启动；Flyway 自动执行 `V3.9.7_0__labshare_kernel.sql`。
3. 验证迁移记录：
   ```sql
   SELECT version, success FROM flyway_schema_history WHERE version = '3.9.7.0';
   ```
4. 验证 7 张表：
   ```sql
   SHOW TABLES LIKE 'eq_stock_ledger';
   SHOW TABLES LIKE 'eq_reservation';
   SHOW TABLES LIKE 'eq_state_log';
   SHOW TABLES LIKE 'eq_audit_log';
   SHOW TABLES LIKE 'eq_idempotency';
   SHOW TABLES LIKE 'eq_domain_event';
   SHOW TABLES LIKE 'eq_apply_approval';
   ```
5. 检查历史回填：
   ```sql
   SELECT resource_type, state, COUNT(*) FROM eq_reservation GROUP BY resource_type, state;
   ```
   预期：房间 `0/1/3` 状态与设备 `1/3/5/6` 状态都有对应占位；终态单据不出现。

## 4. 上线后验收 SQL

### 4.1 实物账对账（必须 0 行）

```sql
SELECT e.equipment_code, e.total_num, IFNULL(SUM(l.total_delta), 0) AS ledger_total,
       e.available_num, IFNULL(SUM(l.available_delta), 0) AS ledger_available
FROM eq_equipment e
LEFT JOIN eq_stock_ledger l ON l.equipment_id = e.id
WHERE e.del_flag = 0
GROUP BY e.id, e.equipment_code, e.total_num, e.available_num
HAVING e.total_num <> IFNULL(SUM(l.total_delta), 0)
    OR e.available_num <> IFNULL(SUM(l.available_delta), 0);
```

### 4.2 时间账孤儿（必须 0 行）

```sql
SELECT r.*
FROM eq_reservation r
LEFT JOIN eq_booking b ON r.resource_type = 'ROOM' AND b.id = r.booking_id
LEFT JOIN eq_apply a ON r.resource_type = 'EQUIPMENT' AND a.id = r.booking_id
WHERE COALESCE(b.id, a.id) IS NULL;
```

### 4.3 发件箱积压

```sql
SELECT status, COUNT(*) FROM eq_domain_event GROUP BY status;
```

`PENDING` 应在 10–20 秒内被调度器消费；持续堆积先看应用日志中的 `[发件箱] 投递失败`。

## 5. 冒烟场景

1. **借用主链路**：提交（带 `Idempotency-Key` 连续点两次）→ 一级审批 → 二级审批/特批 → 借出 → 归还；检查 `eq_stock_ledger` 有 `BORROW_OUT` 与 `RETURN`，`eq_reservation` 从 `CONFIRMED` 到 `ACTIVE` 再到 `RELEASED`。
2. **场地预约**：提交同一场地重叠时段应被拒；审核、签到、完成；检查 `eq_reservation` 状态与 `eq_state_log`。
3. **维修**：报修后设备 `available_num=0`；验收后恢复；检查 `REPAIR_OUT/REPAIR_IN`。
4. **盘点**：有未录入项时完成应被拒；盘亏后总量不得低于在借数。
5. **幂等冲突**：同一 `Idempotency-Key` 换请求体应返回“同一个幂等键不能用于不同请求”。
6. **通知**：续借/维修/爽约后 20 秒内 `eq_notice` 出现记录，`eq_domain_event` 变为 `PUBLISHED`。

## 6. 回滚

### 6.1 应用回滚

1. 停新服务，启动旧包。
2. 旧包启动前设置：
   ```yaml
   spring:
     flyway:
       enabled: false
   ```
   或至少配置 `spring.flyway.ignore-migration-patterns=*:missing`，避免旧包不认识 `3.9.7.0` 而启动失败。
3. 旧代码不读写新表，库存仍走旧字段；新表数据保留，便于再次上线。

### 6.2 数据回滚

- 本次没有改旧表结构，不需要删列/改列。
- 若必须彻底回退，先备份再删除 7 张新表；删除后 `flyway_schema_history` 中的 `3.9.7.0` 记录也要清理，否则下次启动会认为已执行。
- 不建议在旧代码运行期间删除新表：新代码可能仍在其他实例运行。

## 7. 已知限制

- 发件箱调度使用 `@Scheduled`，多实例靠 `PENDING → SENDING` CAS 抢单；未接入 Quartz 集群前，实例数不宜过多。
- 时间账的冲突查询已切到 `eq_reservation`；`eq_apply` 的旧 `sumOccupied` 仅保留作回溯，不再参与新逻辑。
- 现有 `eq_*` 基线尚未纳入 Flyway；全新环境必须先有旧表，再执行本迁移。
- 回滚窗口内不要同时运行新旧代码写库存，否则两个事实源会再次分叉。
