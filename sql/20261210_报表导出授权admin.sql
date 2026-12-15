-- 统计报表导出按钮补给超级管理员，避免 admin 只能看页面不能导出
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT 'PB_RPT_ADMIN_GRANT', 'f6817f48af4fb3af11b9e8bf182f618b', 'PB_RPT_EXPORT', NOW()
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_role_permission
  WHERE role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND permission_id = 'PB_RPT_EXPORT'
);
