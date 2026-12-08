-- 注意：该页面对应的前台目录为views/eqnotice文件夹下
-- 如果你想更改到其他目录，请修改sql中component字段对应的值


-- 主菜单
INSERT INTO sys_permission(id, parent_id, name, url, component, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_route, is_leaf, keep_alive, hidden, hide_tab, description, status, del_flag, rule_flag, create_by, create_time, update_by, update_time, internal_or_external)
VALUES ('179636543813701', NULL, 'eq_notice', '/eqnotice/eqNoticeList', 'eqnotice/EqNoticeList', NULL, NULL, 0, NULL, '1', 0.00, 0, NULL, 1, 0, 0, 0, 0, NULL, '1', 0, 0, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0);

-- 新增
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636543813702', '179636543813701', '添加eq_notice', NULL, NULL, 0, NULL, NULL, 2, 'eqnotice:eq_notice:add', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0, 0, '1', 0);

-- 编辑
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636543813703', '179636543813701', '编辑eq_notice', NULL, NULL, 0, NULL, NULL, 2, 'eqnotice:eq_notice:edit', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0, 0, '1', 0);

-- 删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636543813704', '179636543813701', '删除eq_notice', NULL, NULL, 0, NULL, NULL, 2, 'eqnotice:eq_notice:delete', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0, 0, '1', 0);

-- 批量删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636543813705', '179636543813701', '批量删除eq_notice', NULL, NULL, 0, NULL, NULL, 2, 'eqnotice:eq_notice:deleteBatch', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0, 0, '1', 0);

-- 导出excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636543813706', '179636543813701', '导出excel_eq_notice', NULL, NULL, 0, NULL, NULL, 2, 'eqnotice:eq_notice:exportXls', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0, 0, '1', 0);

-- 导入excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636543813707', '179636543813701', '导入excel_eq_notice', NULL, NULL, 0, NULL, NULL, 2, 'eqnotice:eq_notice:importExcel', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:58', NULL, NULL, 0, 0, '1', 0);

-- 角色授权（以 admin 角色为例，role_id 可替换）
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813708', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813701', NULL, '2026-12-04 14:23:58', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813709', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813702', NULL, '2026-12-04 14:23:58', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813810', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813703', NULL, '2026-12-04 14:23:58', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813811', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813704', NULL, '2026-12-04 14:23:58', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813812', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813705', NULL, '2026-12-04 14:23:58', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813813', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813706', NULL, '2026-12-04 14:23:58', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636543813814', 'f6817f48af4fb3af11b9e8bf182f618b', '179636543813707', NULL, '2026-12-04 14:23:58', '127.0.0.1');