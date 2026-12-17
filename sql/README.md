# SQL 使用说明

## 只需要执行一个文件

```
jeecg-boot-init.sql
```

这是一份完整快照（mysqldump，167 张表 + 全部演示数据，v2.0.1 智汇中枢版：含资源智图 / 智配方案菜单与 20 个角色授权），导入后系统即可直接使用。

> 脚本里的 `airag_model.credential` 与示例报表模板中的 `apiKey` 已替换为 `YOUR_API_KEY_HERE`：AI 助手要用真实模型时，请在后端「AI 能力 → 模型配置」里填自己的 Key，仓库不保存任何密钥。制度问答的个人 API Key 只保存在使用者浏览器 `localStorage`，不写入数据库。

```powershell
mysql -h127.0.0.1 -P3306 -uroot -proot -e "CREATE DATABASE `jeecg-boot` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -h127.0.0.1 -P3306 -uroot -proot --default-character-set=utf8mb4 jeecg-boot < jeecg-boot-init.sql
```

导入后应有的数据量（发布前实测，v2.0.1 智汇中枢版）：

| 项目 | 数量 |
|---|---|
| 表 | 167 |
| 账号 sys_user | 23 |
| 角色 sys_role | 21 |
| 菜单/按钮权限 sys_permission | 819 |
| 角色授权 sys_role_permission | 1429 |
| 设备分类 eq_category | 6 |
| 设备 eq_equipment | 12 |
| 借用申请 eq_apply | 15 |
| 借还流水 eq_record | 8 |
| 维修单 eq_repair | 4 |
| 通知 eq_notice | 15 |
| 场地 eq_room | 8 |
| 场地预约 eq_booking | 12 |
| 耗材 eq_consumable | 10 |
| 耗材领用 eq_consume_record | 9 |
| 资产调拨 eq_transfer | 5 |
| 资产报废 eq_disposal | 5 |
| 资产盘点 eq_stocktake | 3 |
| 智能助手问答 eq_ai_faq | 15 |
| 库存流水 eq_stock_ledger | 12 |
| 预约占用 eq_reservation | 12 |

## 其余脚本是什么

按日期命名的脚本（`20261206_*`、`20261207_*`、`角色权限初始化.sql`、`dept_rebuild_20261207.sql`、`设备大厅菜单与图片_20261207.sql`，以及平台升级新增的 `实验室资源平台扩展建表.sql`、`实验室资源平台菜单与权限.sql`、`实验室智能助手建表.sql`、`AI能力菜单启用.sql`、`平台首页一级菜单.sql`、`20261210_*`、`20261215_运营看板菜单下线.sql`、`20261217_大屏隐藏路由.sql`、`20261217_labshare_v2.0_资源智图与智配.sql`）是开发过程中逐个功能上线时的增量改动，**内容已经全部包含在全量脚本里**，属于变更留痕，新环境不需要重复执行。

`backup_before_*.sql` 是改动前的库备份，仅用于回溯，不要导入新库。

`设备借用系统建表.sql` 是 `eq_*` 七张业务表的建表语句，供查阅表结构，全量脚本里已包含。
