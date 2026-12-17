-- 2026-12-17 v1.6.0 · 恢复暗色数据大屏（顶级隐藏路由）
-- 说明：v1.5 下线运营看板时把 PM_EQ_BOARD_MAIN 一并软删，导致 /board-center/eqBoard 404。
--       前端首页「运营概览」右上角「数据大屏」按钮与已交付全量快照均按本状态；
--       新环境导入 jeecg-boot-init.sql 后无需再执行本脚本，仅作为变更留痕与旧库升级用。
UPDATE `sys_permission`
SET `parent_id` = NULL, `del_flag` = 0, `hidden` = 1, `update_time` = NOW()
WHERE `id` = 'PM_EQ_BOARD_MAIN';