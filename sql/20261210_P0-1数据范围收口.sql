-- P0-1 数据范围收口：保管员、实验室负责人只应看本院系单据，导出接口不做行级过滤，
-- 因此收回这三类单据的导出按钮，导出保留给设备管理员、审计员、统计报表员。
DELETE rp FROM sys_role_permission rp
JOIN sys_role r ON r.id = rp.role_id
JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.role_code IN ('eq_keeper', 'eq_lab_manager')
  AND p.perms IN (
    'eqtransfer:eq_transfer:exportXls',
    'eqdisposal:eq_disposal:exportXls',
    'eqstocktake:eq_stocktake:exportXls'
  );
