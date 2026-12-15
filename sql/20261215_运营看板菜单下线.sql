-- 2026-12-15 运营看板菜单下线
-- 背景：运营看板的元素（趋势、活跃度、状态分布、排行）已全部并入平台首页 EqPortalHome.vue，独立菜单冗余
-- 处理：
--   1. 软删除一级菜单「运营看板」及其子菜单「数据大屏」「运营工作台」（del_flag=1，可回退）
--   2. 「统计报表」未并入首页（利用率、借用TOP10、近12个月维修费用 + Excel导出，统计报表员/设备处审计员在用），
--      提为一级菜单保留，url/component 不变，静态落地路径不变
-- 备份：sql\backup_before_board_menu_remove_20261215.sql

-- 1. 下线运营看板菜单组
UPDATE sys_permission
SET del_flag = 1, update_by = 'admin', update_time = NOW()
WHERE id IN ('PM_EQ_BOARD', 'PM_EQ_BOARD_MAIN', '9502685863ab87f0ad1134142788a385')
  AND del_flag = 0;

-- 2. 统计报表提为一级菜单（排在原运营看板的位置）
UPDATE sys_permission
SET parent_id = NULL,
    sort_no = 4.00,
    icon = 'ant-design:bar-chart-outlined',
    update_by = 'admin',
    update_time = NOW()
WHERE id = 'PM_EQ_REPORT'
  AND del_flag = 0;

-- 校验
SELECT id, parent_id, name, url, component, sort_no, icon, del_flag
FROM sys_permission
WHERE id IN ('PM_EQ_BOARD', 'PM_EQ_BOARD_MAIN', '9502685863ab87f0ad1134142788a385', 'PM_EQ_REPORT', 'PB_RPT_EXPORT')
ORDER BY del_flag, sort_no;
