-- 注意：该页面对应的前台目录为views/eqrecord文件夹下
-- 如果你想更改到其他目录，请修改sql中component字段对应的值


-- 主菜单
INSERT INTO sys_permission(id, parent_id, name, url, component, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_route, is_leaf, keep_alive, hidden, hide_tab, description, status, del_flag, rule_flag, create_by, create_time, update_by, update_time, internal_or_external)
VALUES ('179636542765401', NULL, 'eq_record', '/eqrecord/eqRecordList', 'eqrecord/EqRecordList', NULL, NULL, 0, NULL, '1', 0.00, 0, NULL, 1, 0, 0, 0, 0, NULL, '1', 0, 0, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0);

-- 新增
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636542765402', '179636542765401', '添加eq_record', NULL, NULL, 0, NULL, NULL, 2, 'eqrecord:eq_record:add', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0, 0, '1', 0);

-- 编辑
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636542765403', '179636542765401', '编辑eq_record', NULL, NULL, 0, NULL, NULL, 2, 'eqrecord:eq_record:edit', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0, 0, '1', 0);

-- 删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636542765404', '179636542765401', '删除eq_record', NULL, NULL, 0, NULL, NULL, 2, 'eqrecord:eq_record:delete', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0, 0, '1', 0);

-- 批量删除
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636542765405', '179636542765401', '批量删除eq_record', NULL, NULL, 0, NULL, NULL, 2, 'eqrecord:eq_record:deleteBatch', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0, 0, '1', 0);

-- 导出excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636542765406', '179636542765401', '导出excel_eq_record', NULL, NULL, 0, NULL, NULL, 2, 'eqrecord:eq_record:exportXls', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0, 0, '1', 0);

-- 导入excel
INSERT INTO sys_permission(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES ('179636542765407', '179636542765401', '导入excel_eq_record', NULL, NULL, 0, NULL, NULL, 2, 'eqrecord:eq_record:importExcel', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', '2026-12-04 14:23:47', NULL, NULL, 0, 0, '1', 0);

-- 角色授权（以 admin 角色为例，role_id 可替换）
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765408', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765401', NULL, '2026-12-04 14:23:47', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765409', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765402', NULL, '2026-12-04 14:23:47', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765410', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765403', NULL, '2026-12-04 14:23:47', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765411', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765404', NULL, '2026-12-04 14:23:47', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765412', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765405', NULL, '2026-12-04 14:23:47', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765413', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765406', NULL, '2026-12-04 14:23:47', '127.0.0.1');
INSERT INTO sys_role_permission (id, role_id, permission_id, data_rule_ids, operate_date, operate_ip) VALUES ('179636542765414', 'f6817f48af4fb3af11b9e8bf182f618b', '179636542765407', NULL, '2026-12-04 14:23:47', '127.0.0.1');