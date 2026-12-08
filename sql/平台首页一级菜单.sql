-- 平台首页改为一级菜单（避免目录 + 二级路由在刷新时被 404 兜底）
-- 1. 停用之前的“工作台”目录与子菜单
UPDATE sys_permission SET del_flag = 1 WHERE id IN ('cede58d7f2d511f1aabc005056c00001', 'cede5b8cf2d511f1aabc005056c00001');

-- 2. 新增一级菜单“平台首页”，直接挂页面组件
SET @home_id = REPLACE(UUID(), '-', '');

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, del_flag, status, create_by, create_time)
VALUES (@home_id, NULL, '平台首页', '/portal/home', 'eqportal/EqPortalHome', 1, NULL, NULL, 1, NULL, NULL, 0.30, 1, 'ant-design:home-outlined', 1, 1, 0, 0, 0, 1, 'admin', NOW());

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), r.id, @home_id, NOW() FROM sys_role r;

SELECT @home_id AS home_id;
