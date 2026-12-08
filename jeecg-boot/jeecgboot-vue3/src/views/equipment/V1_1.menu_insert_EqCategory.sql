-- 注意：该页面对应的前台目录为views/equipment文件夹下
-- 如果你想更改到其他目录，请修改sql中component字段对应的值


-- 主菜单
INSERT INTO sys_permission(id, parent_id, name, url, component, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_route, is_leaf, keep_alive, hidden, hide_tab, description, status, del_flag, rule_flag, create_by, create_time, update_by, update_time, internal_or_external)
VALUES ('179636537605201', NULL, 'eq_category', '/equipment/eqCategoryList', 'equipment/EqCategoryList', NULL, NULL, 0, NULL, '1', 0.00, 0, NULL, 1, 0, 0, 0, 0, NULL, '1', 0, 0, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0);

-- 新增
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636537605202', '179636537605201', '添加eq_category', NULL, NULL, 0, NULL, NULL, 2, 'equipment:eq_category:add', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0, 0, '1', 0);

-- 编辑
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636537605203', '179636537605201', '编辑eq_category', NULL, NULL, 0, NULL, NULL, 2, 'equipment:eq_category:edit', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0, 0, '1', 0);

-- 删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636537605204', '179636537605201', '删除eq_category', NULL, NULL, 0, NULL, NULL, 2, 'equipment:eq_category:delete', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0, 0, '1', 0);

-- 批量删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636537605205', '179636537605201', '批量删除eq_category', NULL, NULL, 0, NULL, NULL, 2, 'equipment:eq_category:deleteBatch', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0, 0, '1', 0);

-- 导出excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636537605206', '179636537605201', '导出excel_eq_category', NULL, NULL, 0, NULL, NULL, 2, 'equipment:eq_category:exportXls', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0, 0, '1', 0);

-- 导入excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636537605207', '179636537605201', '导入excel_eq_category', NULL, NULL, 0, NULL, NULL, 2, 'equipment:eq_category:importExcel', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:22:56', NULL, NULL, 0, 0, '1', 0);

-- 角色授权（以 admin 角色为例，role_id 可替换）
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605208', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605201', NULL, '2026-12-04 14:22:56', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605209', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605202', NULL, '2026-12-04 14:22:56', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605210', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605203', NULL, '2026-12-04 14:22:56', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605211', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605204', NULL, '2026-12-04 14:22:56', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605212', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605205', NULL, '2026-12-04 14:22:56', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605213', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605206', NULL, '2026-12-04 14:22:56', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636537605214', 'f6817f48af4fb3af11b9e8bf182f618b', '179636537605207', NULL, '2026-12-04 14:22:56', '127.0.0.1');