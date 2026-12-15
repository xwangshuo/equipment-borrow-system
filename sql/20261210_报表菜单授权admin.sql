-- 统计报表菜单补给超级管理员（admin 的角色权限不是自动全量，需要显式授权）
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT 'PM_RPT_ADMIN_GRANT', 'f6817f48af4fb3af11b9e8bf182f618b', 'PM_EQ_REPORT', NOW()
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_role_permission
  WHERE role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND permission_id = 'PM_EQ_REPORT'
);
