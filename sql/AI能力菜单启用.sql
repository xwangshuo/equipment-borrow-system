-- 启用 JeecgBoot 自带 AI 模块（AI 应用平台 / 知识库 / 模型配置 / AI 聊天等）
-- 背景：原始 sys_permission 中 “AI应用平台”(1892553163993931777) 的 del_flag=1，且 parent_id 为空串、无 redirect，
--       导航不显示、直接访问父路径会落到错误页。这里改为新建一级目录 “AI 能力”，把原 10 个子菜单迁移过来。

-- 1. 新建一级目录（component 用 RouteView，与其它业务目录一致；redirect 指向应用管理）
INSERT INTO sys_permission
(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms_type,
 sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description,
 create_by, create_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('PM_AI', NULL, 'AI 能力', '/super/airag', 'layouts/RouteView', 1, NULL, '/super/airag/aiapp/AiAppList',
 0, '0', 4.00, 1, 'ant-design:robot-outlined', 0, 0, 0, NULL, 'AI 应用、知识库、模型与智能体',
 'admin', NOW(), 0, 0, '1', 0)
ON DUPLICATE KEY UPDATE
  name = VALUES(name), url = VALUES(url), component = VALUES(component),
  redirect = VALUES(redirect), sort_no = VALUES(sort_no), del_flag = 0;

-- 2. 把原 AI 应用平台下的子菜单挂到新目录
UPDATE sys_permission SET parent_id = 'PM_AI' WHERE parent_id = '1892553163993931777';

-- 3. 隐藏原节点，避免重复菜单
UPDATE sys_permission SET del_flag = 1 WHERE id = '1892553163993931777';

-- 4. 授权给全部角色（admin 角色 ID 单独包含）
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(r.id, 'PM_AI')), 28)), r.id, 'PM_AI', NOW()
FROM sys_role r
WHERE (r.id LIKE 'R%' OR r.id = 'f6817f48af4fb3af11b9e8bf182f618b')
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = 'PM_AI');

-- 5. 校验
SELECT id, name, url, component, redirect, parent_id, del_flag
FROM sys_permission
WHERE id = 'PM_AI' OR parent_id = 'PM_AI'
ORDER BY sort_no;
