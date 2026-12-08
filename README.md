# 设备借用与预约管理系统

信息系统开发实训课程项目：基于 **JeecgBoot 3.9.6 + Vue 3 + Spring Boot 3 + MySQL 8 + Redis** 的设备借用与预约管理系统。

克隆本仓库后，按下面 5 步即可在本地跑出**完整效果**（含 12 台设备、15 条申请、维修单、通知、23 个演示账号与全部菜单权限）。

## 功能概览

- **设备大厅**：按图片浏览设备，直接发起借用申请（图片随仓库提供，无需额外上传）。
- **设备台账**：设备分类、设备信息、库存与状态维护。
- **借用申请**：时段容量校验、学生 3 天上限、7 天/5 台以上自动转二级审批、续借、取消。
- **审批**：教师一级审批、院系负责人二级审批、特批、代录意见、不能自批。
- **借出/归还**：保管员登记借出扣库存、归还回补库存，借还流水可查。
- **维修**：报修、派单、完成维修、验收三权分离。
- **通知中心**：超期提醒、系统公告、未读角标。
- **角色权限**：1 个系统超级管理员 + 20 个业务角色，菜单/按钮/数据范围三层控制，934 条授权。

## 一、环境要求

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 17+（实测 21） | 源码 release 17，本仓库实测用 JDK 21 编译通过 |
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

`sql/jeecg-boot-init.sql` 是一份完整快照，导入后即得到：150 张表、23 个账号、21 个角色、751 条菜单/按钮权限、934 条角色授权、12 台设备、15 条借用申请、8 条借还流水、4 张维修单、8 条通知。

> `sql/` 下其余按日期命名的是开发过程的增量脚本，内容**已包含**在全量脚本里，不需要再执行。

## 三、改两处配置

编辑 `jeecg-boot/jeecg-boot/jeecg-module-system/jeecg-system-start/src/main/resources/application-dev.yml`：

1. **数据源**（约 300 行前）：默认就是 `127.0.0.1:3306/jeecg-boot`、`root/root`，与上一步一致时无需修改。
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

首次安装约 1 GB、约 10 分钟（实测 9 分 40 秒）。仓库里的 `.npmrc` 固定了 npmmirror 源，与 `pnpm-lock.yaml` 记录的下载地址一致；如果你要换回官方源，需删除 `.npmrc` 并重新生成 lockfile，否则 pnpm 11 会因 tarball 地址不匹配而拒绝安装。

打开 <http://localhost:3100>（端口见 `.env` 的 `VITE_PORT`，接口经 `/jeecgboot` 代理到 `http://localhost:8080/jeecg-boot`）。

## 六、演示账号（密码统一 `123456`）

| 账号 | 角色 | 能做什么 |
|---|---|---|
| `admin` | 超级管理员 | 账号、角色、菜单、字典配置 |
| `eqstudent` | 学生 | 提交申请、3 天上限、只看本人 |
| `eqteacher` | 教师 | 一级审批，也可提交申请 |
| `eqleader` | 院系负责人 | 二级审批、代录意见 |
| `eqkeeper` | 保管员 | 登记借出与归还 |
| `eqtech` / `eqdispatch` / `eqcheck` | 维修三权 | 处理 → 派单 → 验收互不越权 |
| `eqaudit` | 审计员 | 六模块只读 + 导出 |

完整 23 个账号见 [文档/角色与权限设计.md](文档/角色与权限设计.md) 第七节；推荐演示路线见 [文档/答辩演示说明.md](文档/答辩演示说明.md)。

## 目录结构

```
.
├── jeecg-boot/                 # 后端 + 前端源码（已剔除 node_modules、target、dist）
│   ├── jeecg-boot/             # Spring Boot 后端多模块工程
│   └── jeecgboot-vue3/         # Vue3 + Vite 前端工程
├── sql/                        # 全量初始化脚本 + 开发过程增量脚本
├── 文档/                       # 操作手册、角色权限设计、答辩说明、审查报告
├── deploy/                     # 一键脚本与环境配置模板（供原有运行包使用）
└── 开发环境说明.md
```

业务代码位置：后端 `org.jeecg.modules.eq*`，前端 `jeecgboot-vue3/src/views/eq*`。

## 已验证（发布前实测）

- `sql/jeecg-boot-init.sql` 在 MySQL 8.0.36 全新库导入成功，150 张表，数据量与开发库一致（23 账号 / 934 授权 / 15 申请）。
- 后端 `mvn ... package` 从本仓库源码直接编译打包成功（JDK 21，约 1 分钟）。
- 前端 `pnpm install`（pnpm 11.29，npmmirror 源）9 分 40 秒完成，`pnpm build` 成功产出 `dist/`。

## 常见问题

| 现象 | 处理 |
|---|---|
| 后端启动报 Redis 连接失败 | 先启动 Redis（`redis-server`） |
| 8080 被占用 | 结束占用进程或改 `server.port` |
| 前端 3100 打不开 | 确认 `pnpm install` 跑完、无报错 |
| 登录验证码错误 | 验证码过期，刷新登录页 |
| 上传失败 | 检查 `jeecg.path.upload` 目录是否存在且可写 |
| 中文路径编译乱码 | 加 `-Dfile.encoding=UTF-8`，不影响运行 |

## 说明

- 本项目基于 JeecgBoot 3.9.6（Apache-2.0），业务代码为自研。
- 仓库不含 `node_modules`、`target`、`dist`、`tools` 工具压缩包与历史数据库备份；克隆后按上文构建。
- 课程用的一键运行包（约 1 GB，内置 JRE/MySQL/Redis/Nginx）体积超出 Git 仓库限制，未随仓库分发，需要时另行索取。
- 演示数据中的姓名、学号等均为课程演示用途。
