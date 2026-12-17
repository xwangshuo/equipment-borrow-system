# LabShare Platform v2.0 升级蓝图 —— 「智汇中枢 · LABPULSE」

- 日期：2026-12-17
- 基线：v1.6.0（台面动效 BENCH MOTION）
- 主题：从「资源在线登记」升级为「**看得见 · 配得准 · 答得明**」的智慧共享中枢
- 参与：MainAgent + 3 个并行 Agent（前端体验 / 智图智配后端 / 智能助手 2.0）

---

## 0. 三条主线与验收总目标

| 主线 | 用户价值 | 交付 |
|---|---|---|
| **资源智图** `EqAtlas` | 一屏看清每栋楼、每层、每间实验室的实时状态、今日排程、室内设备与负载 | `/equipment-center/eqAtlas` + `GET /eqatlas/eqAtlas/overview` |
| **智配方案** `EqSmart` | 说出场景/时间/人数，自动生成「设备组合 + 场地推荐 + 缺口与替代」方案卡 | `/equipment-center/eqSmart` + `GET /eqsmart/eqSmart/scenes`、`/match` |
| **智能助手 2.0** | 从关键词问答升级为「工具注册表 + 可解释调用轨迹 + 内置评测集」，并新增同类替代推荐 | `POST /eqai/eqAi/ask` 增 `tool`；`GET /eqai/eqAi/tools`、`GET /eqai/eqAi/eval` |

工程要求：后端可编译、单测通过、jar 重建重启；前端 `pnpm build` 成功；生产包实机走查 0 控制台错误、0 网络失败、390×844 无横向溢出；`prefers-reduced-motion` 仍降级。

---

## 1. 资源智图（EqAtlas）

### 1.1 接口契约

`GET /eqatlas/eqAtlas/overview`（登录即可，无需额外权限）→ `Result.OK(Map)`，`result` 结构：

```json
{
  "generatedAt": "2026-12-17 15:30:00",
  "summary": {
    "roomsTotal": 8, "roomsOpen": 7, "roomsBusy": 1, "roomsFree": 5, "roomsSoon": 1, "roomsClosed": 1,
    "equipmentKinds": 12, "equipmentUnits": 57, "equipmentAvailable": 39,
    "todayBookings": 4, "occupancyRate": 12, "busiestRoom": "计算机实验室 A301"
  },
  "buildings": [
    {
      "name": "实验楼",
      "rooms": [
        {
          "id": "room-001", "name": "计算机实验室 A301", "roomCode": "A301", "roomType": "1",
          "building": "实验楼", "floorNo": "3", "capacity": 40, "openStart": "08:00", "openEnd": "22:00",
          "status": "1",
          "liveState": "busy|soon|free|closed",
          "liveLabel": "使用中|40 分钟后有预约|空闲|维护中",
          "liveDetail": "至 16:00 · 课程设计",
          "currentBooking": { "id": "", "applicantName": "", "purpose": "", "startTime": "2026-12-17 14:00:00", "endTime": "2026-12-17 16:00:00", "numPeople": 20, "status": "3" },
          "nextBooking": null,
          "todayBookingCount": 2,
          "todayBookings": [
            { "id": "", "applicantName": "", "purpose": "", "startTime": "", "endTime": "", "numPeople": 20, "status": "1" }
          ],
          "equipment": [
            { "id": "eq-001", "equipmentName": "联想台式机", "equipmentCode": "EQ-001", "location": "综合楼 305", "totalNum": 10, "availableNum": 8, "status": "1" }
          ],
          "equipmentTotal": 10, "equipmentAvailable": 8,
          "utilization": 35, "heat": 35
        }
      ]
    }
  ],
  "unassignedEquipment": [
    { "id": "eq-002", "equipmentName": "数字示波器", "equipmentCode": "EQ-002", "categoryId": "cate-002", "location": "实验楼 B202", "totalNum": 5, "availableNum": 4, "status": "1" }
  ]
}
```

### 1.2 计算口径（必须与现有业务一致）

- 数据源：`eq_room`、`eq_equipment`、`eq_booking`（均 `del_flag=0`；设备另排除 `status='4'` 已报废）。
- 预约状态：`0 待审核、1 已通过、2 已驳回、3 使用中、4 已完成、5 已取消、6 已爽约`。占用/统计有效状态 = `1,3`（当前占用）；今日排程包含 `0,1,3,4` 且 `booking_date = 今天`（或 `start_time` 落在今天），按 `start_time` 升序。
- `liveState`（按服务器当前时间）：
  - 房间 `status != '1'` → `closed`，label `维护中/停用`；
  - 当前时间落在某条有效预约 `[start_time, end_time)`（status `1` 或 `3`）→ `busy`，`liveDetail` 带结束时间和用途；
  - 60 分钟内有有效预约开始（status `0/1`）→ `soon`；
  - 其余 → `free`（未到开放时间可写 `08:00 开放`）。
- `utilization` / `heat`：今日有效预约（`1,3,4`）与开放时段的重叠分钟数 ÷ 开放总分钟数 × 100，四舍五入，封顶 100。`occupancyRate` = 当前 `roomsBusy / roomsOpen`（百分比整数）。
- 设备归属房间：用房间名里的编号（如 `A301 / B203 / 305 / 101`）与 `equipment.location` 做不区分大小写的编号匹配；匹配不上的放入 `unassignedEquipment`。
- `summary.equipmentKinds` = 设备类别数（记录数），`equipmentUnits` = `SUM(total_num)`，`equipmentAvailable` = `SUM(available_num)`。
- `busiestRoom` = 今日 `utilization` 最高的房间名（都为 0 时为 `—`）。

### 1.3 前端 `EqAtlas.vue` 要求

- 文件：`src/views/eqatlas/EqAtlas.vue`、`src/views/eqatlas/EqAtlas.api.ts`（必须自带全部样式，遵循台面设计令牌与 `motion.less` 动效约定：只动 `transform/opacity`、入场 `backwards`、`prefers-reduced-motion` 继承全局降级）。
- 布局：页头（标题「资源智图」+ 实时生成时间 + 刷新按钮）→ KPI 条（开放场地 / 使用中 / 空闲 / 今日预约 / 设备点位 / 当前占用率）→ 主区左「空间态势」建筑页签（实验楼 / 机房楼 / 综合楼 等，来自数据）+ 楼层泳道 + 房间卡片（状态灯、容量、设备数、负载热条、`liveLabel`）→ 主区右「房间档案」：选中房间的名称/位置/容量/开放时间、今日排程时间轴（按房间开放时段等比定位预约块，标注时间与用途）、室内设备清单（名称、可借/总数、状态）、快捷按钮（去场地预约 `/equipment-center/eqRoomBooking`、去设备大厅 `/equipment-center/eqEquipmentHall`）→ 底部「馆外设备点位」卡片流（`unassignedEquipment`，可借数/总数与库存条）。
- 交互：默认选中「使用中」房间或第一个房间；切换建筑/点击房间更新档案；刷新保留选中；空数据/接口失败要有占位与重试，不白屏。
- 观感：有「数字孪生作战图」气质——深色或浅色台面对比均可，但必须与全站青绿台面体系协调；至少包含扫描光带、房间卡错峰入场、状态灯脉冲、负载条生长等动效；390 宽度下纵向堆叠不溢出。
- 图标：只用已确认打包在本地的 ant-design 图标（如 `appstore-outlined / calendar-outlined / bar-chart-outlined / file-text-outlined / tool-outlined / swap-outlined / inbox-outlined / message-outlined`），不要引入新图标库依赖。

---

## 2. 智配方案（EqSmart）

### 2.1 场景模板

`GET /eqsmart/eqSmart/scenes` → `Result.OK({ defaultDate: "2026-12-18", scenes: [Scene] })`

```json
{
  "key": "embedded", "name": "嵌入式开发", "icon": "chip", "desc": "树莓派 + 示波器 + 万用表，覆盖嵌入式实验全流程",
  "items": [ { "name": "树莓派实验套件", "need": 2 }, { "name": "数字示波器", "need": 1 } ],
  "roomKeywords": ["嵌入式", "电子", "实验室"],
  "tips": ["高价值设备建议提前 1 天提交申请"]
}
```

固定 6 个场景（名称必须能匹配台账设备名，后端按 `equipment_name` 包含关系匹配）：

| key | 名称 | 设备（need） | 场地关键词 |
|---|---|---|---|---|
| `embedded` | 嵌入式开发 | 树莓派实验套件×2、数字示波器×1、数字万用表×2、无线 AP×1 | 嵌入式、电子、实验室 |
| `network` | 网络工程 | 华为交换机×2、无线 AP×2、戴尔服务器×1、联想台式机×2 | 网络、机房 |
| `electronics` | 电子测量与调试 | 数字示波器×2、数字万用表×2、联想台式机×1 | 电子、实验 |
| `showcase` | 汇报展示 | 爱普生投影仪×1、希沃电子白板×1、联想台式机×1 | 会议、多媒体、研讨 |
| `maker` | 3D 智造 | 3D 打印机×2、树莓派实验套件×2、联想台式机×1 | 创客、人工智能、实验室 |
| `media` | 文档数字化 | 佳能扫描仪×1、惠普激光打印机×2、联想台式机×2 | 办公、机房、实验室 |

### 2.2 匹配接口

`GET /eqsmart/eqSmart/match?scene={key}&date=YYYY-MM-DD&start=HH:mm&end=HH:mm&people={int}` → `Result.OK(MatchResult)`

```json
{
  "request": { "sceneKey": "embedded", "sceneName": "嵌入式开发", "date": "2026-12-18", "start": "09:00", "end": "12:00", "people": 20, "durationHours": 3.0 },
  "score": 78,
  "verdict": "有缺口 · 可调整",
  "verdictTone": "warn",
  "summary": "4 类设备中 3 类可满足；推荐 2 个可用场地，首选 嵌入式实验室 B203。",
  "equipmentPlan": [
    {
      "id": "eq-006", "name": "数字万用表", "categoryId": "cate-002", "categoryName": "测试测量",
      "need": 2, "available": 0, "total": 8, "location": "实验楼 B203", "status": "2",
      "enough": false, "state": "short|ok|empty|maintenance", "coverage": 0,
      "reason": "维修中，当前 0 台可借，缺 2 台",
      "alternatives": [
        { "id": "eq-002", "name": "数字示波器", "available": 4, "total": 5, "location": "实验楼 B202", "categoryName": "测试测量", "reason": "同属测试测量类，可借 4 台" }
      ]
    }
  ],
  "roomPlan": [
    {
      "id": "room-007", "name": "嵌入式实验室 B203", "building": "实验楼", "floorNo": "2", "capacity": 20,
      "openStart": "09:00", "openEnd": "21:00", "score": 95, "fit": "perfect|good|tight",
      "available": true, "conflict": false, "reasons": ["容量 20 人，刚好匹配", "09:00-12:00 在开放时段内", "与现有预约无冲突"],
      "todayBookings": 1, "utilization": 20
    }
  ],
  "tips": ["数字万用表 当前维修中，可改借同类的数字示波器或关注归还动态"],
  "actions": { "hallPath": "/equipment-center/eqEquipmentHall", "bookingPath": "/equipment-center/eqRoomBooking" }
}
```

计算规则：

- 参数缺省：`date` 默认明天、`start` 默认 09:00、`end` 默认 12:00、`people` 默认 1；非法/ end<=start / 未知 scene → `Result.error("...")`（success=false，中文提示）。
- **设备**：按场景 `items` 逐项匹配 `eq_equipment`（`del_flag=0` 且 `status != '4'`，`equipment_name` 包含名称）；`available>=need` → `ok`；`0<available<need` → `short`（coverage=available/need）；`available=0` 且 `status='2'` → `maintenance`，否则 `empty`；`coverage = min(100, round(available/need*100))`。
- **替代推荐**：对 `available < need` 的设备，找同 `category_id` 的其他设备（`available>0`，`status='1'`），按 `available` 降序取前 3；`reason` 说明同类与可借数。
- **场地**：`eq_room` `status='1'`、`del_flag=0`、`capacity >= people`、`open_start <= start && open_end >= end`、`eq_booking`（status `0,1,3` 且时间重叠）无冲突；再查 `eq_reservation`（`resource_type='ROOM'`、state `HELD/CONFIRMED/ACTIVE` 且时间重叠）兜底，冲突则排除并在 `conflict` 标记（被排除的房间可放 `alternatives` 之外，仅返回可用房间，最多 4 个）。
- **场地得分**：60 起；容量刚好匹配（people ≤ capacity ≤ people×2）加 25，≤ ×2.5 加 18，其余加 8；命中 `roomKeywords` 加 10；今日利用率 < 30% 加 5；封顶 100。`fit`：≥90 perfect、≥75 good、其余 tight。`reasons` 必须写明容量、开放时段、冲突检查三条以上依据。
- **总分** = round(设备平均覆盖 × 70 + (有可用场地 ? 30 : 0))；`verdict`：设备全覆盖且有场地 → `方案可行`（tone ok）；score≥50 → `有缺口 · 可调整`（warn）；否则 `暂不可行 · 请调整`（bad）。
- **tips**：至少 2 条——有缺口设备逐条提示替代/维修；通用提示如「提交借用后需审批，建议至少提前 1 天」「场地预约通过后请按时签到，爽约将记入记录」。无可用场地时追加「该时段无满足人数与开放时段的场地，可尝试缩短时长或改期」。

### 2.3 前端 `EqSmart.vue` 要求

- 文件：`src/views/eqsmart/EqSmart.vue`、`src/views/eqsmart/EqSmart.api.ts`，全部自带样式，遵循设计令牌与动效约定。
- 布局：页头（「智配方案」+ 副标题「说需求 · 自动配设备与场地」）→ 需求编排区：6 个场景卡（图标 + 名称 + 描述 + 设备预览，可点击选中，入场错峰）→ 时间/人数条（日期 input[type=date]、开始/结束时间、人数、主按钮「生成方案」；loading 态）→ 结果区：总分环（SVG 环形进度 + 读数滚动）+ 结论徽标 + 摘要 + 操作按钮；设备方案卡（每项：名称/需求/可借/总量、覆盖条生长、state 徽标、缺口原因、替代推荐 chips）；场地推荐卡（排名、匹配分、fit 标签、依据列表、今日预约/利用率）；tips 列表；未生成时显示引导空状态与示例场景。
- 调用：进入页面先 `GET /scenes` 渲染场景；默认选中第一个并把日期设为 `defaultDate`；点击「生成方案」调 `match`；API 失败给出可见提示（页面内 alert 块，不白屏）。参数为 `people>=1`。
- 细节：所有读数字用 `EqCountUp.vue`（`/@/views/equipment/components/EqCountUp.vue`）或自写滚动；条形/环形入场动画 `backwards`；390 宽度无横向溢出。
- 与 AI 助手建议问题衔接：建议问题「嵌入式实验要什么设备」可保留在助手内，不强制跳转。

---

## 3. 智能助手 2.0（后端 `org.jeecg.modules.eqai`）

只允许修改 `eqai` 包内文件与新增 `eqai` 下的类；保留原有请求/响应字段兼容。

### 3.1 工具注册表

- 在服务内建立统一的工具注册表（可用枚举/内部类/独立类实现）：`name`（英文点分）、`label`（中文）、`description`、`intent`、`samples`（2–3 条示例问法）、`readOnly=true`。
- 工具清单（name / intent / label）：
  1. `assistant.greeting` / greeting / 问候与能力介绍
  2. `platform.stats` / stats / 平台资源总览
  3. `todo.pending` / todo / 待办统计
  4. `stock.low` / lowstock / 低库存预警
  5. `room.availability` / room / 场地空闲查询
  6. `consumable.stock` / consumable / 耗材库存查询
  7. `scene.recommend` / recommend / 实验场景设备推荐
  8. `equipment.inventory` / equipment / 设备可借量查询
  9. `equipment.alternative` / alternative / 同类替代推荐（**新增**）
  10. `faq.rules` / faq / 制度规则问答
  11. `assistant.fallback` / fallback / 未匹配兜底
- `POST /eqai/eqAi/ask` 返回在原 `{intent, answer, items, suggestions}` 基础上新增：
  `"tool": { "name": "equipment.inventory", "label": "设备可借量查询", "description": "...", "readOnly": true, "elapsedMs": 12 }`
- `GET /eqai/eqAi/tools` → `Result.OK({ "total": 11, "tools": [ { "name", "label", "description", "intent", "samples": [...], "readOnly": true } ] })`

### 3.2 新增 `alternative` 意图

- 触发：问题含 `替代 / 平替 / 换一个 / 换成别的 / 还有别的 / 其他同类 / 同类的还有 / 借完了还能借` 等，且能识别设备名或别名（复用 `EQUIP_ALIAS`）；放在 `equipment` 泛化规则之前判断。
- 行为：找到被指设备后，列出同 `category_id` 且 `available_num>0`、`status='1'` 的其他设备（最多 3 条 items，含 title/desc/tag/tone），回答中说明「原设备可借 X 台；同类可替代：…」；若无同类可借，明确回答暂无同类可替代并给出去设备大厅/改期的建议。无法识别设备时回退到 `faq`。
- 需要注入 `IEqCategoryService` 或 `EqCategoryMapper` 取类别名（可选，取不到用 `categoryId` 兜底）。若替代逻辑里用到 `EqEquipmentService` 现有方法即可。

### 3.3 内置评测集

- `GET /eqai/eqAi/eval`：按顺序调用真实 `ask(question, null)`，对比 `intent`，返回：
  `{ "total": 12, "passed": 12, "accuracy": 100.0, "avgMs": 8.5, "generatedAt": "2026-12-17 16:00:00", "cases": [ { "question": "...", "expectedIntent": "equipment", "actualIntent": "equipment", "pass": true, "ms": 3 } ] }`
- 固定用例至少覆盖：greeting、stats、todo、lowstock、room、consumable、recommend、equipment、alternative、faq（2 条）、fallback。**必须保证全部 pass**（以实际关键词路由为准微调用例或路由；不能伪造结果）。

### 3.4 前端智能助手页（由 Agent A 完成）

- `EqAi.api.ts` 增加 `getAiTools()`、`getAiEval()`；`EqAiAssistant.vue` 在数据模式页头增加「工具注册表 N 项 · 评测 12/12」可展开条（展示工具徽标 + 描述，点击示例问题直接提问），每条 bot 回复下方若有 `tool` 显示小标签「工具 · {label} · {elapsedMs}ms」。
- 接口失败时静默隐藏面板，不影响原聊天流程。

---

## 4. 菜单与权限（Main 负责）

- 在 `PM_EQ`（资源中心）下新增：
  - `PM_EQ_SMART`：名称「智配方案」，url `/equipment-center/eqSmart`，component `eqsmart/EqSmart`，sort_no 1.2，menu_type 1，is_route 1，is_leaf 1，icon `ant-design:appstore-outlined`（复用本地已打包图标）
  - `PM_EQ_ATLAS`：名称「资源智图」，url `/equipment-center/eqAtlas`，component `eqatlas/EqAtlas`，sort_no 1.3，menu_type 1，is_route 1，is_leaf 1，icon `ant-design:bar-chart-outlined`
- 角色授权：所有拥有 `PM_EQ_HALL` 的角色，同样授予这两个菜单。
- 增量脚本：`sql/20261217_labshare_v2.0_资源智图与智配.sql`；由 Main 在本地 `jeecg-boot` 库执行并回写 `sys_permission`/`sys_role_permission`。
- 门户首页 `SERVICES` 增加两项入口（智配方案 / 资源智图），路径与菜单一致，确保 `accessiblePaths` 过滤后可见。

---

## 5. 并行分工与文件归属（禁止越界修改）

| 角色 | 负责文件 | 约束 |
|---|---|---|
| **Agent A 前端体验** | `jeecgboot-vue3/src/views/eqatlas/**`（新建）、`src/views/eqsmart/**`（新建）、`src/views/eqportal/EqPortalHome.vue`、`src/views/eqai/EqAi.api.ts`、`src/views/eqai/EqAiAssistant.vue` | 不改后端 Java、不改数据库/SQL/dist、不改 `design/*` 全局样式（新样式写在各自 SFC/独立 less 内）；不执行 `pnpm build`、不重启服务 |
| **Agent B 智图智配后端** | `org/jeecg/modules/eqatlas/**`（新建）、`org/jeecg/modules/eqsmart/**`（新建）、对应测试 | 只读复用现有 service/mapper，不改表结构、不改其他包、不打包不重启 |
| **Agent C 智能助手 2.0** | `org/jeecg/modules/eqai/**`、对应测试（如有） | 不改其他包、不打包不重启；保持原 `/ask` 兼容 |
| **Main** | SQL、构建、重启、E2E、文档、Git、交付 | 合并审查与最终验收 |

公共约束：UTF-8；中文注释/文案；不新增 npm/Maven 依赖；不使用网络 CDN；不改演示数据；不提交密钥；不删除既有文件。

---

## 6. 验收清单（Main 执行）

1. 后端：`mvn -pl jeecg-module-system/jeecg-system-biz -am -DskipTests=false test`（或项目可用等价命令）相关测试通过；`mvn -pl jeecg-module-system/jeecg-system-start -am -DskipTests package` 成功；重启 8080 后 `overview / scenes / match / ask / tools / eval` 均 200 且口径正确。
2. 前端：`pnpm build` 成功。
3. 实机（开发 3100 + 生产 dist）：登录 → 首页新入口 → 资源智图（切换建筑/点房间/刷新）→ 智配方案（选场景/生成/查看替代与场地）→ 智能助手（工具注册表 + 提问 + 轨迹）→ 控制台错误 0、网络失败 0；390×844 五页 `scrollWidth == innerWidth`；`prefers-reduced-motion` 降级仍生效。
4. 截图/GIF + `平台升级记录-v2.0-汇智中枢-20261217.md` + Git 提交。