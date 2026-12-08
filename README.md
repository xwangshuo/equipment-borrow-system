# 设备借用与预约管理系统

信息系统开发实训课程项目：基于 **JeecgBoot 3.9.6 + Vue 3 + Spring Boot 3 + MySQL 8 + Redis** 开发的设备借用与预约管理系统。

## 功能概览

- **设备大厅**：按图片浏览设备，直接发起借用申请。
- **设备台账**：设备分类、设备信息、库存与状态维护。
- **借用申请**：时段容量校验、学生 3 天上限、7 天/5 台以上自动转二级审批、续借、取消。
- **审批**：教师一级审批、院系负责人二级审批、特批、代录意见、不能自批。
- **借出/归还**：保管员登记借出扣库存、归还回补库存，借还流水可查。
- **维修**：报修、派单、完成维修、验收三权分离。
- **通知中心**：超期提醒、系统公告、未读角标。
- **角色权限**：1 个系统超级管理员 + 20 个业务角色，菜单/按钮/数据范围三层控制，881 条授权。

## 目录结构

```
.
├── jeecg-boot/                 # 后端 + 前端源码（已剔除 node_modules、target、dist）
│   ├── jeecg-boot/             # Spring Boot 后端多模块工程
│   └── jeecgboot-vue3/         # Vue3 + Vite 前端工程
├── sql/                        # 建表、角色权限、演示数据、全量初始化脚本
├── 文档/                       # 实训操作手册、角色权限设计、答辩说明、审查报告
├── tools/                      # Maven、Node 便携压缩包（不纳入 Git）
├── deploy/                     # 一键运行脚本（配合“一键运行包”使用）
└── 开发环境说明.md
```

## 快速体验（推荐）

直接使用配套的 **一键运行包**：解压后双击 `启动系统.bat`，不需要安装 JDK、MySQL、Redis、Node。

- 访问地址：`http://localhost:3100`
- 管理员：`admin / 123456`
- 学生：`eqstudent / 123456`
- 教师：`eqteacher / 123456`

完整账号见 `文档/角色与权限设计.md` 第七节。

## 源码运行

见 [开发环境说明.md](开发环境说明.md)。核心命令：

```bash
# 后端
mvn -pl jeecg-module-system/jeecg-system-start -am -DskipTests package
java -jar jeecg-module-system/jeecg-system-start/target/jeecg-system-start-3.9.6.jar --spring.profiles.active=dev

# 前端
pnpm install
pnpm dev
```

## 数据库

`sql/jeecg-boot-init.sql` 是完整初始化脚本（150 张表 + 演示数据），可直接导入 `jeecg-boot` 库：

```bash
mysql -uroot -proot jeecg-boot < sql/jeecg-boot-init.sql
```

其余增量脚本（角色权限、部门重建、菜单调整、演示数据）在 `sql/` 下按日期命名。

## 技术要点

- 时段容量校验：`start_time < 新结束 AND end_time > 新开始` 统计占用，提交/编辑/审批/续借统一校验。
- 状态机 CAS：`UPDATE ... WHERE id=? AND status=?`，防止双击、重试、并发审批造成越级或重复处理。
- 设备行锁：审批前 `SELECT ... FOR UPDATE`，避免并发审批把同一时段卖超。
- 数据范围：申请按 `create_by`、借还按本人申请、通知按 `user_id` + 全员公告过滤，详情接口同步校验。
- 超期提醒：Quartz 每天 8:00 扫描 `status in (3,5) AND end_time < now()`，写通知并按 `apply_id + create_time` 去重。

## 说明

- 本项目基于 JeecgBoot 3.9.6（Apache-2.0），业务代码位于 `org.jeecg.modules.eq*` 包与 `jeecgboot-vue3/src/views/eq*` 目录。
- 仓库内不含 `node_modules`、`target`、`dist` 和运行包二进制，克隆后按开发环境说明构建。
- 一键运行包体积较大（约 700 MB），通过网盘/微信发送，不放在 Git 仓库中。
