-- 注意：该页面对应的前台目录为views/eqrepair文件夹下
-- 如果你想更改到其他目录，请修改sql中component字段对应的值


-- 主菜单
INSERT INTO sys_permission(id, parent_id, name, url, component, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_route, is_leaf, keep_alive, hidden, hide_tab, description, status, del_flag, rule_flag, create_by, create_time, update_by, update_time, internal_or_external)
VALUES ('179636541206101', NULL, 'eq_repair', '/eqrepair/eqRepairList', 'eqrepair/EqRepairList', NULL, NULL, 0, NULL, '1', 0.00, 0, NULL, 1, 0, 0, 0, 0, NULL, '1', 0, 0, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0);

-- 新增
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636541206102', '179636541206101', '添加eq_repair', NULL, NULL, 0, NULL, NULL, 2, 'eqrepair:eq_repair:add', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0, 0, '1', 0);

-- 编辑
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636541206103', '179636541206101', '编辑eq_repair', NULL, NULL, 0, NULL, NULL, 2, 'eqrepair:eq_repair:edit', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0, 0, '1', 0);

-- 删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636541206104', '179636541206101', '删除eq_repair', NULL, NULL, 0, NULL, NULL, 2, 'eqrepair:eq_repair:delete', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0, 0, '1', 0);

-- 批量删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636541206105', '179636541206101', '批量删除eq_repair', NULL, NULL, 0, NULL, NULL, 2, 'eqrepair:eq_repair:deleteBatch', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0, 0, '1', 0);

-- 导出excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636541206106', '179636541206101', '导出excel_eq_repair', NULL, NULL, 0, NULL, NULL, 2, 'eqrepair:eq_repair:exportXls', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0, 0, '1', 0);

-- 导入excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636541206107', '179636541206101', '导入excel_eq_repair', NULL, NULL, 0, NULL, NULL, 2, 'eqrepair:eq_repair:importExcel', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:32', NULL, NULL, 0, 0, '1', 0);

-- 角色授权（以 admin 角色为例，role_id 可替换）
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206208', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206101', NULL, '2026-12-04 14:23:32', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206209', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206102', NULL, '2026-12-04 14:23:32', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206210', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206103', NULL, '2026-12-04 14:23:32', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206211', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206104', NULL, '2026-12-04 14:23:32', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206212', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206105', NULL, '2026-12-04 14:23:32', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206213', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206106', NULL, '2026-12-04 14:23:32', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636541206214', 'f6817f48af4fb3af11b9e8bf182f618b', '179636541206107', NULL, '2026-12-04 14:23:32', '127.0.0.1');