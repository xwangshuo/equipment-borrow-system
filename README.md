# LabShare Platform（实验室资源共建共享平台）

信息系统开发实训课程项目：基于 **JeecgBoot 3.9.6 + Vue 3 + Spring Boot 3 + MySQL 8 + Redis** 的实验室资源平台，覆盖**设备借用审批、场地预约、耗材领用、资产调拨/报废/盘点、资产状态内核与双账本、资源智图、智配方案、智能助手 2.0、统计报表与全站动效系统**。

克隆本仓库后，按下面 5 步即可在本地跑出**完整效果**（167 张表、23 个演示账号、12 台设备、12 条场地预约、10 种耗材、15 条申请、5 条调拨、5 条报废、3 次盘点、15 条 AI 问答，全部菜单与授权）。

## 功能概览

- **平台首页（`/portal`）**：登录默认落地。身份区 + 全局搜索 + 6 个实时指标 + **10 个服务入口**（按菜单权限动态过滤，智配方案 / 资源智图置顶）+ 资源热度 + 我的待办 + 最新通知；「运营概览」右上角可进入暗色**数据大屏**（隐藏路由 `/board-center/eqBoard`，不进侧边栏），大屏右上角可一键返回首页。
- **资源中心**：设备大厅（按图浏览并直接申请）、场地预约（日程视图与时段冲突检测）、场地台账、设备台账、设备分类、耗材库存（低库存预警）。
- **资源智图（`/equipment-center/eqAtlas`）**：3 栋建筑 / 8 间场地 / 12 类 57 台设备的实时态势图——楼层泳道 + 房间卡 + 今日排程时间轴 + 室内设备 + 馆外点位，点选房间即可联动房间档案与设备清单。
- **智配方案（`/equipment-center/eqSmart`）**：6 个实验场景模板，选择日期 / 时段 / 人数后一键生成匹配总分、设备组合（含缺口原因与同类替代）与场地推荐（含匹配依据）。
- **业务办理**：借用申请（时段容量校验、学生 3 天上限、7 天/5 台以上转二级审批、续借、取消）、借还记录、耗材领用。
- **审批链**：教师一级审批、院系负责人二级审批、特批、代录意见、不能自批。
- **资产运维**：维修（报修→派单→完工→验收三权分离）、资产调拨、资产报废（残值处理方式）、资产盘点（盘盈盘亏）、通知中心（含已读回执）。
- **资产内核**：统一资产状态机与状态流水（`eq_state_log`）、库存双账本（`eq_stock_ledger`，出入库逐笔记账）、领域事件与幂等表（`eq_domain_event`/`eq_idempotency`）、操作审计（`eq_audit_log`）、角色规则（`eq_role_rule`）、预约占用（`eq_reservation`）。
- **平台首页看板**：核心指标、设备状态分布、近 14 天借用趋势、场地热度与耗材领用排行、维修成本趋势、我的待办与最新通知，已全部并入 `/portal` 首页。
- **统计报表**（一级菜单）：设备利用率 TOP20、借用 TOP10、近 12 个月维修费用，支持导出 Excel（统计报表员 / 设备处审计员可用）。
- **智能助手 2.0（`/equipment-center/eqAi` → 智能助手）**：**业务查询**内置 11 个工具注册表与 12 条评测集（100%，平均 ~11ms），每轮回答附工具调用轨迹（名称 / 标签 / 耗时），不依赖外部大模型、断网也能用；**制度问答**接入 DeepSeek（兼容 OpenAI Chat Completions 协议），由使用者在本机浏览器填写自己的 API Key（只存 `localStorage`，不落库、不记日志），也可填写第三方 API 地址与模型名。
- **角色权限**：1 个超级管理员 + 20 个业务角色，菜单/按钮/数据范围三层控制，1389 条授权。
- **界面与动效（v1.6 台面动效 BENCH MOTION）**：独立动效层 `src/design/motion.less`（令牌、19 个关键帧、Ant Design 通用微交互、`prefers-reduced-motion` 降级）与读数滚动组件 `EqCountUp`；登录页、首页、设备大厅、统计报表、智能助手、数据大屏各有专属入场与数据动效，标准 Jeecg 列表页自动获得表格行、弹窗、按钮、输入框微交互。

## 一、环境要求

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 17+（实测 21） | 源码 release 17 |
| Maven | 3.9.x | 需自行安装（仓库不带压缩包） |
| MySQL | 8.0.x | 默认 3306，库名 `jeecg-boot`，字符集 utf8mb4 |
| Redis | 5.x / 7.x | 默认 6379，无密码 |
| Node | 18+（实测 22） | `package.json` 要求 `^18 || >=20` |
| pnpm | 8+ | `corepack enable pnpm` 或 `npm i -g pnpm` |

## 二、克隆并导入数据库

```bash
# GitHub（主仓）
git clone https://github.com/xwangshuo/equipment-borrow-system.git
# Gitee 镜像（国内访问更快，内容与主仓一致）
git clone https://gitee.com/wangshuo207130/equipment-borrow-system.git

cd equipment-borrow-system
```

建库并导入全量脚本（一次性完成，含所有演示数据）：

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot -e "CREATE DATABASE \`jeecg-boot\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -h127.0.0.1 -P3306 -uroot -proot --default-character-set=utf8mb4 jeecg-boot < sql/jeecg-boot-init.sql
```

`sql/jeecg-boot-init.sql` 是当前资产内核版的完整快照，导入后即得到：

| 内容 | 数量 |
|---|---|
| 表 | 167 |
| 账号 / 角色 | 23 / 21 |
| 菜单与按钮权限 / 角色授权 | 819 / 1429 |
| 设备分类 / 设备 | 6 / 12 |
| 场地 / 场地预约 | 8 / 12 |
| 耗材 / 领用记录 | 10 / 9 |
| 借用申请 / 借还流水 / 维修单 / 通知 | 15 / 8 / 4 / 15 |
| 调拨 / 报废 / 盘点 | 5 / 5 / 3 |
| 库存流水 / 预约占用 | 12 / 12 |
| AI 问答知识库 | 15 |

> `sql/` 下其余按日期命名的脚本是开发过程的增量改动，内容**已包含**在全量脚本里，新环境不需要再执行。

## 三、改两处配置

编辑 `jeecg-boot/jeecg-boot/jeecg-module-system/jeecg-system-start/src/main/resources/application-dev.yml`：

1. **数据源**：默认就是 `127.0.0.1:3306/jeecg-boot`、`root/root`，与上一步一致时无需修改。
2. **上传目录**（`jeecg.path.upload`）：默认是 Linux 路径 `/opt/upFiles`，Windows 下必须改成实际目录，例如 `D:/upFiles`，否则头像/附件上传会失败。

Redis 默认 `127.0.0.1:6379`、无密码，本地起一个即可。

## 四、启动后端

```bash
cd jeecg-boot/jeecg-boot
mvn -pl jeecg-module-system/jeecg-system-start -am -DskipTests package
java -jar jeecg-module-system/jeecg-system-start/target/jeecg-system-start-3.9.6.jar --spring.profiles.active=dev
```

端口 `8080`，上下文路径 `/jeecg-boot`。

## 五、启动前端

```bash
cd jeecg-boot/jeecgboot-vue3
pnpm install            # 仓库自带 .npmrc（npmmirror 源），与 lockfile 一致，直接安装即可
pnpm dev
```

打开 <http://localhost:3100>，登录后默认进入平台首页 `/portal`（端口见 `.env` 的 `VITE_PORT`，接口经 `/jeecgboot` 代理到 `http://localhost:8080/jeecg-boot`）。

## 六、演示账号

演示账号默认密码 `123456`，但**四个管理账号已改为独立强口令**，完整口令见交付包 `01-一键运行/管理员口令.md`：

| 账号 | 角色 | 能做什么 |
|---|---|---|
| `admin` | 超级管理员 | 账号、角色、菜单、字典配置（强口令） |
| `eqstudent` | 学生 | 提交借用申请、场地预约，3 天上限，只看本人 |
| `eqteacher` | 教师 | 一级审批，也可提交申请 |
| `eqleader` | 院系负责人 | 二级审批、代录意见 |
| `eqkeeper` | 保管员 | 登记借出与归还 |
| `eqtech` / `eqdispatch` / `eqcheck` | 维修三权 | 处理 → 派单 → 验收互不越权 |
| `eqaudit` | 审计员 | 各模块只读 + 导出（强口令） |

完整 23 个账号见 [文档/角色与权限设计.md](文档/角色与权限设计.md) 第七节；演示路线见 [文档/答辩演示说明.md](文档/答辩演示说明.md)，平台架构见 [文档/实验室资源平台-门户与信息架构.md](文档/实验室资源平台-门户与信息架构.md)。

## 目录结构

```
.
├── jeecg-boot/                 # 后端 + 前端源码（已剔除 node_modules、target、dist）
│   ├── jeecg-boot/             # Spring Boot 后端多模块工程
│   └── jeecgboot-vue3/         # Vue3 + Vite 前端工程
├── sql/                        # 全量初始化脚本 + 开发过程增量脚本
├── 文档/                       # 操作手册、角色权限设计、答辩说明、升级方案、审查报告
├── deploy/                     # 一键脚本与环境配置模板（供原有运行包使用）
└── 开发环境说明.md
```

## 代码位置

- 后端业务：`org.jeecg.modules.eq*`
  - 借用：`eqapply`、`eqrecord`、`eqequipment`、`eqnotice`、`eqrepair`
  - 场地/耗材：`eqroom`、`eqbooking`、`eqconsumable`、`eqconsumerecord`
  - 资产：`eqtransfer`、`eqdisposal`、`eqstocktake`
  - 资产内核：`eqkernel`（状态机、双账本、领域事件、幂等、审计）、`eqcommon`（数据范围）
  - 平台：`eqboard`（首页看板与统计报表）、`eqatlas`（资源智图）、`eqsmart`（智配方案）、`eqai`（智能助手 2.0 与制度问答自带 Key）
- 前端页面：`jeecgboot-vue3/src/views/` 下的 `eqportal`、`eqatlas`、`eqsmart`、`eqbooking`、`eqroom`、`eqconsumable`、`eqconsume`、`eqasset`、`eqboard`、`eqai`、`eqapply`、`eqequipment` 等

## 已验证（发布前实测）

- `sql/jeecg-boot-init.sql` 在 MySQL 8.0.36 全新库导入成功：167 张表、23 账号、817 条权限、1389 条授权，场地/耗材/资产/报表/AI 演示数据齐全。
- 后端 `mvn ... package` 从本仓库源码编译打包成功（2026-12-15，含资产内核 `eqkernel`、`eqcommon` 与 9 条单测）。
- 前端 `pnpm install` + `pnpm build` 成功产出 `dist/`（2026-12-15，含首页看板与统计报表改动）。
- 新增 11 条单元测试全部通过：
  ```bash
  mvn -pl jeecg-module-system/jeecg-system-biz -am test \
      -DskipTests=false -Dtest=EqBizRulesTest,EqConsumeRecordServiceIssueTest,EqBookingServiceDurationTest,EqDisposalServiceDisposeTest \
      -Dsurefire.failIfNoSpecifiedTests=false
  ```
  覆盖：12 小时精确比较、报废可处置数、续借权限、耗材发放 CAS、预约时长、报废数量。
- 匿名访问业务接口返回 `401 token为空`（未登录不可读业务数据）。
- v1.6.0（2026-12-17）：后端重建 jar（`EqBoardMapper` 在借口径改为 `status IN ('3','5')` 并新增 `onLoanNum` 在借台数）、前端 `pnpm build` 成功；开发包与生产包实测首页 / 数据大屏 / 设备大厅 / 统计报表 / 智能助手 / 登录页动效无报错，1440×900 与 390×844 无横向溢出，控制台 0 报错、网络 0 失败。
- v2.0.1（2026-12-17）：新增资源智图、智配方案、智能助手 2.0 与制度问答自带 API Key（BYOK）。后端重建 jar 并重启，新增 22 条相关单测全部通过（`EqAtlasRulesTest(4)`、`EqAtlasServiceImplTest(1)`、`EqSmartServiceImplTest(4)`、`EqAiToolRegistryTest(4)`、`EqAiServiceImplTest(6)`、`EqAiPolicyServiceImplTest(3)`）；生产包实测资源智图 / 智配方案 / 智能助手（11 工具、12/12 评测）/ 制度问答 Key 弹窗、401 脱敏报错、mock 成功回答与多轮上下文、清除 Key、390×844 无横向溢出，控制台 0 报错、网络 0 失败。

## 已知限制

- 217 条手工测试用例尚未逐条执行，只有上述 11 条自动化用例有执行记录；答辩演示建议只承诺"借用审批—借出—归还—超期"主链路已跑通。
- 设备台账与维修列表目前为全校只读，供应商按企业过滤为下一阶段。
- 耗材发放与报废已补并发/数量校验，但未做压力测试。
- 图片上传目录需按部署机路径调整；自建 5 个页面已通过 390×844 无横向溢出检查，标准 Jeecg 列表页未专门适配窄屏。
- 智能助手「业务查询」是规则引擎 + 工具注册表（关键词加权 + 实时查库 + FAQ），不调用大模型；「制度问答」调用 DeepSeek，需要使用者填写自己的 API Key（仅存本机浏览器），无 Key 时尝试服务端 airag 模型配置，详见 `文档/实验室资源平台-AI辅助能力说明.md` 与 `文档/平台升级记录-v2.0-智汇中枢-20261217.md`。

## 常见问题

| 现象 | 处理 |
|---|---|
| 后端启动报 Redis 连接失败 | 先启动 Redis（`redis-server`） |
| 8080 被占用 | 结束占用进程或改 `server.port` |
| 前端 3100 打不开 | 确认 `pnpm install` 跑完、无报错 |
| 登录后落到分析页而不是 `/portal` | 清 Redis 的 `sys:cache:def_index` 缓存或重启后端（默认首页缓存在 Redis 里） |
| 登录验证码错误 | 验证码过期，刷新登录页 |
| 上传失败 | 检查 `jeecg.path.upload` 目录是否存在且可写 |
| 中文路径编译乱码 | 加 `-Dfile.encoding=UTF-8`，不影响运行 |

## 说明

- 本项目基于 JeecgBoot 3.9.6（Apache-2.0），业务代码为自研。
- 仓库不含 `node_modules`、`target`、`dist`、`tools` 工具压缩包与历史数据库备份；克隆后按上文构建。
- 课程用的一键运行包（约 1 GB，内置 JRE/MySQL/Redis/Nginx）体积超出 Git 仓库限制，未随仓库分发；请从 GitHub Releases 下载 `LabShare-Platform-v2.0.1.zip`，或从 Gitee Releases 下载源码包 `LabShare-Platform-v2.0.1-src.zip`。
- 演示数据中的姓名、学号等均为课程演示用途。
- SQL 脚本中模型（OpenAI / DeepSeek / 智谱）的 API Key 已替换为 `YOUR_API_KEY_HERE`；要用真实 AI 回答，请在后端「AI 能力 → 模型配置」里填自己的 Key。

## 版本记录

| 版本 | 日期 | 内容 |
|---|---|---|
| v2.0.1 | 2026-12-17 | 制度问答支持自带 API Key（BYOK 直连 DeepSeek，本机保存、401 脱敏、失败引导）；一键包更新后端 jar / 前端 dist / 初始化 SQL |
| v2.0.0 | 2026-12-17 | 「智汇中枢 · LABPULSE」：资源智图 `/eqAtlas`、智配方案 `/eqSmart`、智能助手 2.0（11 工具 + 12 评测 + 调用轨迹）、首页 10 个服务入口（新入口置顶） |
| v1.6.0 | 2026-12-17 | 台面动效 BENCH MOTION 全站动效系统、数据大屏隐藏路由入口、在借口径修复（已借出 + 超期未还）、暗色令牌与死数据清理 |
| v1.3.0 | 2026-12-15 | 一键运行包重建（167 表、资产内核与双账本、一键包启动修复）、六人分工文档 |
| v1.2.0 | 2026-12-15 | 资产状态内核与双账本、首页看板合并、统计报表一级菜单、品牌统一 LabShare Platform |
| v1.1.1 / v1.1.0 | 2026-12-08 | 首页菜单收编、运营工作台、制度问答 AI；场地 / 耗材 / 资产 / AI / 门户基础版 |

## 提交与分支规范

提交信息统一用 `类型(范围): 说明`（`feat` 新功能、`fix` 修复、`docs` 文档、`chore` 杂务），分支按 `main`（稳定可交付）/ `dev`（集成）/ `feat|fix|docs/xxx`（任务分支）管理，版本用 `vX.Y.Z` 标签。详见 [提交规范.md](提交规范.md)。
