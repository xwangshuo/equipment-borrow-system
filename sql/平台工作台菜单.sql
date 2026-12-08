-- 【历史方案，已被 平台首页一级菜单.sql 取代】目录 + 二级路由在冷启动刷新时易被 404 兜底，最终改为一级页面菜单。
-- 平台工作台：一级目录 + 平台首页（登录后默认落地页）
SET @dir_id = REPLACE(UUID(), '-', '');
SET @page_id = REPLACE(UUID(), '-', '');

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, del_flag, status, create_by, create_time)
VALUES (@dir_id, NULL, '工作台', '/portal', 'layouts/RouteView', 1, NULL, '/portal/home', 0, NULL, NULL, 0.50, 0, 'ant-design:home-outlined', 0, 0, 0, 0, 0, 1, 'admin', NOW());

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, del_flag, status, create_by, create_time)
VALUES (@page_id, @dir_id, '平台首页', '/portal/home', 'eqportal/EqPortalHome', 1, NULL, NULL, 1, NULL, NULL, 1.00, 1, NULL, 1, 1, 0, 0, 0, 1, 'admin', NOW());

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), r.id, @dir_id, NOW() FROM sys_role r;

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), r.id, @page_id, NOW() FROM sys_role r;

SELECT @dir_id AS dir_id, @page_id AS page_id;
