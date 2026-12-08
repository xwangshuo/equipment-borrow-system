# JeecgBoot 实训操作手册（设备借用与预约管理系统）

> 实训课：用 JeecgBoot 3.9.6 开发一个自拟题目的管理信息系统
> 关键节点：周二上午第二讲，机房 12，当面交流任务
> 本手册按「环境 → 熟悉框架 → 设计 → 开发 → 收尾 → 答辩」整理，照着做即可。

---

## 一、环境基线（已就绪）

| 组件 | 版本 | 位置 |
|---|---|---|
| JDK | 21.0.11 | `D:\AI\Java\jdk-21`（JAVA_HOME 已配） |
| Maven | 3.9.16 | `D:\AI\Maven\apache-maven-3.9.16`（阿里云镜像，本地仓库 `D:\AI\Maven\repository`） |
| MySQL | 8.0.36 | `D:\AI\MySQL`，Windows 服务已开机自启，端口 3306 |
| Redis | 5.0.14.1 | `D:\AI\Redis`，**手动启动**，端口 6379 |
| Node | 22.23.5 | `D:\AI\NodeJS`（PATH 已指向） |
| pnpm | 11.29.0 | corepack 激活 |
| 前端 | Vite 8.1.4 | `jeecgboot-vue3`，端口 3100 |
| 后端 | Spring Boot 4.1.0 | `jeecg-system-start`，端口 8080 |

- 数据库 `jeecg-boot` 已初始化：143 张表，默认账号 `admin / 123456`
- 日志目录：`D:\AI\jeecg-logs`（backend.out.log、frontend.log）
- 项目路径：`D:\DATA\日常学习\信息系统开发实训\jeecg-boot`

## 二、每天启动与关闭

**一键启动**：项目根目录双击 `start-all.bat`。它会依次检查 MySQL 服务、启动 Redis、启动后端、启动前端，全部就绪后自动打开浏览器，全程约 2 分钟（前端首次启动慢）。停止用 `stop-all.bat`。改过后端代码要生效，先双击 `rebuild-backend.bat`（停后端 → 增量编译 → 重启后端），前端代码改动 Vite 自己热更新。

以下是手动方式，脚本出问题时备用。启动顺序：MySQL（服务已自启）→ Redis → 后端 → 前端。

```powershell
# 0. Redis（若没注册成服务）
cd D:\AI\Redis; .\redis-server redis.windows.conf

# 1. 后端
cd "D:\DATA\日常学习\信息系统开发实训\jeecg-boot\jeecg-boot\jeecg-module-system\jeecg-system-start\target"
java -jar jeecg-system-start-3.9.6.jar --spring.profiles.active=dev

# 2. 前端（另开一个窗口）
cd "D:\DATA\日常学习\信息系统开发实训\jeecg-boot\jeecgboot-vue3"
pnpm dev
```

访问 `http://localhost:3100`。关闭时直接关窗口，或在任务管理器结束 java.exe / node.exe。

改了后端代码必须重新编译和重启；改前端页面 Vite 会热更新，不用重启。

## 阶段一（周二前）：把框架用一遍

目标只有一个：能在 30 分钟内从零做出一个能用的业务模块。

### 动作 1：跑通「建表 → 生成代码 → 配菜单 → 增删改查」

1. 登录系统，左侧菜单进 `低代码开发 → Online表单开发`。
2. 新建一张测试表（例如 `eq_test`），配 4 个字段（名称、数量、状态、备注）。
3. 选中表，点「代码生成」，在配置窗口里：
   - 包名：`org.jeecg.module.equipment`
   - 模块名：`equipment`
   - 勾选生成：entity / mapper / service / controller / vue3 页面
   - 生成路径选到工程目录
4. 重启后端，刷新前端。
5. **验收**：左侧出现新菜单，点进去能新增、编辑、删除、按条件查询。

> 生成的代码里会带一份 `*_menu_insert_*.sql`，如果菜单没自动出现，去 Navicat 执行这份 SQL。

### 动作 2：摸清权限

1. `系统管理 → 角色管理`，新建角色「学生」。
2. 同一页面给角色授权，只勾选设备相关菜单和按钮。
3. `系统管理 → 用户管理`，新建一个学生账号，角色选「学生」。
4. **验收**：用学生账号登录，看不到「系统管理」「低代码开发」等菜单。

### 动作 3：用一次数据字典

1. `系统管理 → 数据字典`，新建字典「设备状态」，编码 `equipment_status`。
2. 加字典项：在库(1)、借出(2)、维修(3)、报废(4)。
3. 回到表单，状态下拉改成字典 `equipment_status`。
4. **验收**：下拉自动带出这四个选项，不用手输。

完成这三件事，周二交流时你就有实物可展示。

## 阶段二（拿到任务后 1~2 天）：需求与数据库设计

产出三样东西：功能清单、角色与业务流、ER 图 + 建表 SQL。

建表规范（JeecgBoot 代码生成依赖这些字段做通用功能）：

```sql
id            varchar(36)  NOT NULL COMMENT '主键',
create_by     varchar(50)  COMMENT '创建人',
create_time   datetime     COMMENT '创建时间',
update_by     varchar(50)  COMMENT '更新人',
update_time   datetime     COMMENT '更新时间',
sys_org_code  varchar(64)  COMMENT '所属部门',
del_flag      tinyint      DEFAULT 0 COMMENT '删除标记',
```

直接执行本目录下 `sql\设备借用系统建表.sql`，六张表就建好了，再按需增删字段。

表清单：`eq_category` 设备分类、`eq_equipment` 设备台账、`eq_apply` 借用申请、`eq_record` 借还记录、`eq_repair` 维修记录、`eq_notice` 通知中心（超期提醒与系统公告）。

## 阶段三（3~4 天）：代码生成主体模块

1. 一次选中六张表，按同一包名 `org.jeecg.module.equipment` 生成。
2. 先生成、先跑通，别急着改。每张表确认「列表能查、表单能存、删除能用」。
3. 生成后统一做三件事：
   - 把 `del_flag` 字段接上框架的删除逻辑；
   - 日期字段统一 `datetime`，前端用日期选择器；
   - 给外键字段（设备、分类）做下拉联查。

**验收**：六张表都能进能出，菜单层级正常，角色能看到对应菜单。

## 阶段四（3~4 天）：业务难点（答辩主要看这里）

### 难点 1：时段容量校验

同一设备在重叠时间段内被占用的台数不能超过总数。在 `EqApplyServiceImpl` 的提交、编辑、审批、续借里统一调用：

```java
// 重叠判定：已有时段开始 < 新时段结束 且 已有时段结束 > 新时段开始
int occupied = applyMapper.sumOccupied(equipmentId, startTime, endTime, excludeApplyId);
int usable = Math.max(totalNum - occupied, 0);
if (num > usable) throw new JeecgBootException("该时段仅剩 " + usable + " 台可借");
```

对应 SQL：

```sql
SELECT IFNULL(SUM(num), 0) FROM eq_apply
WHERE del_flag = 0 AND equipment_id = #{equipmentId}
  AND status IN ('1','3','5','6')   -- 已通过、已借出、已超期、待二级审批都占用容量
  AND start_time < #{endTime} AND end_time > #{startTime}
  AND id <> #{excludeApplyId}
```

审批前再查一次，并先用 `SELECT id FROM eq_equipment ... FOR UPDATE` 锁设备行，避免并发审批把同一时段卖超。

### 难点 2：审批状态机

| 状态 | 含义 | 谁触发 |
|---|---|---|
| 0 | 待审批 | 学生/教师提交 |
| 1 | 已通过（待借出） | 教师一级审批通过，占用该时段容量，不扣库存 |
| 2 | 已驳回 | 教师/负责人审批驳回 |
| 3 | 已借出 | 保管员登记借出，扣减 `available_num`，写 `eq_record.borrow_time` |
| 4 | 已归还 | 保管员登记归还，回补库存 |
| 5 | 已超期 | 定时任务每天 8:00 标记，并写 `eq_notice` |
| 6 | 待二级审批 | 借用 ≥7 天、数量 ≥5 或角色规则要求时自动转二级 |
| 7 | 已取消 | 申请人取消（待审批、待二级审批或已通过未借出） |

规则：`available_num` 表示“当前在库可发放台数”，只在借出时扣减、归还时回补；审批通过只占用该时段的容量，不动物理库存。状态流转用条件 UPDATE（CAS）+ 设备行锁：`UPDATE ... WHERE id=? AND status=?`，返回 0 行就提示“单据状态已变更”，防止双击、重试和并发审批造成的越级或重复处理。

### 难点 3：超期提醒

`系统管理/定时任务`（Quartz）里新建 Job，每天 8:00 执行：扫描 `status in (3,5) 且 end_time < now()` 的申请，批量把 3 置为 `5`，并往 `eq_notice` 插一条通知。通知按 `apply_id + create_time >= end_time` 去重，续借后再次超期会重新提醒。前端首页放一个未读通知角标。

## 阶段五（1~2 天）：权限、菜单与报表

- 菜单：`系统管理 → 菜单管理` 建一级目录「设备管理」，下挂六个子菜单，路径与生成的 vue 文件对应。
- 角色：**20 个业务角色 + 1 个内置系统超级管理员**，分 7 组（平台与监督 2、资产 1、借用申请 6、审批 4、借还经办 2、维修 3、通知报表 2）。20 个角色对应 16 种授权组合，同权限组靠 `eq_role_rule` 的天数/二级审批规则区分；当前 `sys_role_permission` 共 881 条（admin 610 + 业务角色 271），已清理历史孤儿授权。初版 42 个角色中 22 个属于重复授权或没有页面/字段/账号支撑，已合并或删除。框架自带的 test、vue3、dbadeveloper、lowdeveloper、zuhuadmin、aiadmin、chat2bi 已删除。完整清单、测试账号、按钮权限与授权步骤见 `角色与权限设计.md`；初始化用 `sql\角色权限初始化.sql`，权限收窄用 `sql\角色权限优化_20261206.sql`，角色精简用 `sql\角色精简_20261206.sql`。
- 菜单：只保留「首页 / 系统管理 / 设备管理」，AI 应用平台、低代码开发、数据可视化、我的租户、系统监控、消息中心、统计报表、标准权限、组件示例、导航示例、关于均已下架；需要时执行 `UPDATE sys_permission SET del_flag=0,hidden=0 WHERE name='低代码开发';` 再重启后端恢复。
- 业务按钮：审批 / 二级审批 / 特批 / 代录意见 / 借出 / 归还 / 取消 / 续借已在后端实现；维修侧派单 / 完成维修 / 验收三权分离，前端按状态显示。
- 数据范围：申请按 `create_by` 过滤，借还流水按本人申请 ID 过滤，通知按 `user_id` + 全员公告过滤；申请/借还/通知/维修四个详情接口也加了范围校验，审批、借还经办、审计导出角色看全量。设备台账与维修列表目前仍是全校只读，供应商/访客按企业过滤列为下一阶段。前端首页的统计卡和快捷入口按当前账号可访问菜单动态显示。
- 按钮权限：每个按钮有 `perms` 编码（如 `eqapply:eq_apply:add`），在菜单里配按钮权限，角色授权时才勾得到。
- 报表：`统计报表` 菜单为保持界面干净已下架。要做报表先执行 `UPDATE sys_permission SET del_flag=0,hidden=0 WHERE name='统计报表';` 并重启后端，再进「统计报表 → 积木报表」做两张：
  - 设备利用率（按分类统计借用次数/总数量）
  - 借用 Top10（按设备统计申请次数）

## 阶段六（1~2 天）：测试与交付

交付物清单：

1. 可运行系统（本地启动说明 + 账号密码表，admin + 12 个业务测试账号见 `角色与权限设计.md`）
2. 数据库脚本（建表 + 初始化数据 + `sql\角色权限初始化.sql` 20 角色授权 + `sql\角色权限优化_20261206.sql` 权限收窄 + `sql\角色精简_20261206.sql` 角色精简）
3. 实训报告：需求分析 / 系统设计（ER 图、表结构）/ 系统实现（关键代码截图）/ 系统测试（用例表）/ 总结
4. 演示 PPT 或演示脚本

演示脚本（8 分钟，按顺序走一遍，别乱点）：

1. `admin` 登录，看「设备管理」六个菜单与 20 个业务角色。
2. `eqstudent / 123456` 提交一条借用申请（选设备、填时间、用途），列表只显示本人。
3. `eqteacher` 登录，审批学生 3 天以内的申请；若要演示二级审批，用教师/科研人员提交 7 天以上申请，先由指导教师一级审批，再由 `eqleader` 二级审批。
4. `eqleader` 登录做二级审批，`eqkeeper` 登记借出，台账可借数量减 1。
5. 再提交一条重叠时段的申请，被「该时段仅剩 X 台可借」拦截；同容量下可并行提交，审批时再复核。
6. `eqkeeper` 登记归还，可借数量回补；打开借还记录与通知中心看数据。
7. `eqaudit` 登录，六模块只读并导出，证明权限隔离。
8. `eqsys` 登录，只有系统管理，没有业务菜单和按钮。

## 最终演示状态（2026-12-06）

系统已经整理到可直接答辩的状态，详细演示话术见项目根目录 `答辩演示说明.md`。

- 首页：设备总数 12、可借设备 10、待审批 2、超期未还 3、维修中 2；待处理申请和最新通知都有真实数据。首页统计卡、快捷入口、待处理/通知面板会按当前角色可访问菜单过滤，维修技术员不会看到“新建借用申请”和无权进入的页面。
- 六个业务模块：分类 6、设备 12、申请 14（覆盖八种状态）、借还流水 8、维修 4、通知 6。
- 角色数据范围：学生只看到本人 8 条申请、6 条借还流水和本人通知；审批教师看 14 条申请；审计员看全量但只读；保管员只出现借出/归还；维修技术员只出现“完成维修”。后端列表与详情接口同步过滤，不是只做前端隐藏；设备台账/维修列表仍是全校只读，供应商按企业过滤待下一阶段。
- 页面字段：设备分类、借还流水、维修记录、通知中心均改为显示业务名称和状态标签，不再直接显示 `categoryId`、`equipmentId`、`0/1` 这类内部值。
- 表单交互：设备分类、设备、借用单、接收人改为下拉选择；设备台账和维修记录支持状态选择；借还记录改为只读流水，只保留查询与导出。
- 演示数据脚本：`sql\demo_data_20261206.sql`，可重复执行；双击项目根目录 `reset-demo-data.bat` 可一键重置。
- 构建：`cd jeecgboot-vue3 && npm run build` 已通过；前端 3100、后端 8080 正常。

## 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 8080 端口被占用 | 上次的 java 没退 | 任务管理器结束 java.exe，再重启 |
| 前端 3100 打不开 | pnpm dev 没起或报错 | 看 `D:\AI\jeecg-logs\frontend.log` |
| 登录提示验证码错误 | 验证码过期 | 刷新登录页重新输 |
| 生成代码后菜单没出现 | 菜单 SQL 没执行 | Navicat 执行生成的 `*_menu_insert_*.sql` |
| 后端启动报 Redis 连接失败 | Redis 没起 | `cd D:\AI\Redis; .\redis-server redis.windows.conf` |
| mvn 编译慢 | 全量编译含 cloud 模块 | 只编启动模块：`mvn -pl jeecg-module-system/jeecg-system-start -am -DskipTests package` |
| 中文路径乱码 | Maven 控制台编码 | 不影响功能，可加 `-Dfile.encoding=UTF-8` |

## 评分优先顺序（时间不够时按这个砍）

1. 核心业务能跑通、数据能存能查（必须有）
2. 权限隔离正确（必须有）
3. 一个真正的业务难点（时段冲突或状态机，至少留一个）
4. 报表/统计（加分）
5. 界面美化、导出导入（锦上添花）
