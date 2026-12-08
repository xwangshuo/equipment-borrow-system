# deploy 说明

本目录是「一键运行包」部署脚本的源码副本，不能单独运行。

- `scripts/`：启动、停止、初始化数据库、环境自检、重置演示数据/数据库。
- `config/*.template`：MySQL、Redis、Nginx、Spring Boot 外部配置模板。
- `config.ini`：端口与数据库密码配置。
- `*.bat`：双击入口。

这些脚本会自动识别安装目录、创建 ASCII 盘符映射（`subst`），并依次启动 MySQL、Redis、后端和 Nginx。使用时需要把本目录内容放进「一键运行包」的 `01-一键运行` 根目录，与 `runtime/`、`app/`、`web/`、`db/` 同级。

如果只想在本机开发，不需要这些脚本，按 `开发环境说明.md` 用 Maven + pnpm 启动即可。
