-- 实验室智能助手菜单（AI 能力之外的自研模块，一级目录 + 单页）
SET @dir_id = REPLACE(UUID(), '-', '');
SET @page_id = REPLACE(UUID(), '-', '');

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, del_flag, status, create_by, create_time)
VALUES (@dir_id, NULL, '智能助手', '/eqai', 'layouts/RouteView', 1, NULL, '/eqai/assistant', 0, NULL, NULL, 4.50, 0, 'ant-design:message-outlined', 0, 0, 0, 0, 0, 1, 'admin', NOW());

INSERT INTO sys_permission (id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, del_flag, status, create_by, create_time)
VALUES (@page_id, @dir_id, '实验室智能助手', '/eqai/assistant', 'eqai/EqAiAssistant', 1, NULL, NULL, 1, NULL, NULL, 1.00, 1, NULL, 1, 1, 0, 0, 0, 1, 'admin', NOW());

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), r.id, @dir_id, NOW() FROM sys_role r;

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), r.id, @page_id, NOW() FROM sys_role r;

SELECT @dir_id AS dir_id, @page_id AS page_id;
