-- 2026-12-08 首页菜单收编
-- 问题：平台首页(/portal) 与 主页>首页(/dashboard/analysis) 两个“首页”并存
-- 处理：平台首页保留为唯一门面；原“首页”改名“运营工作台”，并入运营看板；主页目录隐藏
-- 备份：sql\backup_before_home_menu_20261208.sql

-- 1. 隐藏“主页”目录（保留记录，便于回退）
UPDATE sys_permission
SET hidden = 1, update_by = 'admin', update_time = NOW()
WHERE id = '1438108176273760258' AND del_flag = 0;

-- 2. 原“首页”改名“运营工作台”，挂到运营看板下（url/component 不动，静态落地路径不变）
UPDATE sys_permission
SET name = '运营工作台',
    parent_id = 'PM_EQ_BOARD',
    sort_no = 1.50,
    hidden = 0,
    update_by = 'admin',
    update_time = NOW()
WHERE id = '9502685863ab87f0ad1134142788a385' AND del_flag = 0;

-- 3. 补齐“运营工作台”的角色授权：与运营看板可见范围一致
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), rp.role_id, '9502685863ab87f0ad1134142788a385', NOW()
FROM sys_role_permission rp
WHERE rp.permission_id = 'PM_EQ_BOARD'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission x
    WHERE x.role_id = rp.role_id
      AND x.permission_id = '9502685863ab87f0ad1134142788a385'
  );

-- 校验
SELECT id, name, url, component, parent_id, sort_no, hidden
FROM sys_permission
WHERE id IN ('1438108176273760258', '9502685863ab87f0ad1134142788a385', '89a94e08f2d711f1aabc005056c00001');

SELECT COUNT(*) AS workbench_role_cnt
FROM sys_role_permission
WHERE permission_id = '9502685863ab87f0ad1134142788a385';
