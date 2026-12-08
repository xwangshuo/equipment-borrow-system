SET NAMES utf8mb4;
USE `jeecg-boot`;

-- ============================================================
-- 设备借用系统 角色精简脚本
-- 执行前备份：sql\backup_before_role_prune_20261206.sql
-- 目标：42 个业务角色 -> 20 个业务角色（+ admin）
-- 原则：
--   1. 保留有独立菜单/按钮或独立业务规则的角色
--   2. 合并“同权限、同职责”的纸面角色
--   3. 删除没有页面、没有账号、没有企业字段支撑的角色
-- ============================================================

-- ---------- 1. 合并岗位补授 ----------
-- 设备分类管理员并入设备管理员：补 6 个分类按钮
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT CONCAT('RPM_', r.id, '_', p.id), r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.id IN ('PB_CAT_ADD','PB_CAT_EDIT','PB_CAT_DEL','PB_CAT_DELB','PB_CAT_EXP','PB_CAT_IMP')
WHERE r.role_code = 'eq_asset_manager'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- 实验室主任并入实验室负责人：补一级审批
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT CONCAT('RPM_', r.id, '_', p.id), r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.id = 'PB_AP_APPROVE'
WHERE r.role_code = 'eq_lab_manager'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- 审批秘书并入院系负责人：补代录意见
INSERT INTO sys_role_permission(id, role_id, permission_id)
SELECT CONCAT('RPM_', r.id, '_', p.id), r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.id = 'PB_AP_REMARK'
WHERE r.role_code = 'eq_dept_leader'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- ---------- 2. 合并后的角色名称与描述 ----------
UPDATE sys_role
SET role_name = '校外人员/校友',
    description = '【借用申请】校外合作人员与校友；单次≤3 天，需院系二级审批与校内担保；数据范围：仅本人'
WHERE role_code = 'eq_external';

UPDATE sys_role
SET description = '【资产】设备台账、分类维护、借还流水、维修记录、通知维护；数据范围：全校'
WHERE role_code = 'eq_asset_manager';

UPDATE sys_role
SET description = '【借还经办】本实验室一级审批、借出、归还、全量查看（小型实验室合并岗）；数据范围：本实验室'
WHERE role_code = 'eq_lab_manager';

UPDATE sys_role
SET description = '【审批】二级审批，并可代录审批意见；数据范围：本院系'
WHERE role_code = 'eq_dept_leader';

-- ---------- 3. 删除被合并角色的业务规则 ----------
DELETE FROM eq_role_rule WHERE role_code IN ('eq_lab_teacher','eq_alumni');

UPDATE eq_role_rule
SET remark = '校外人员/校友统一按 3 天、院系二级审批、校内担保执行'
WHERE role_code = 'eq_external';

-- ---------- 4. 删除 22 个纸面角色 ----------
-- 清单：演示观察员、安全管理员、纪检监察员、设备分类管理员、台账登记员、设备档案员、
--       资产盘点员、资产调拨员、报废经办员、实验指导教师、校友、实验室主任、审批秘书、
--       发放员、归还验收员、超期催还员、损坏定责员、报修人、外部维修商、数据分析员、
--       设备供应商、访客
DELETE ur FROM sys_user_role ur
JOIN sys_role r ON r.id = ur.role_id
WHERE r.role_code IN (
  'eq_super_admin','eq_security_admin','eq_discipline','eq_category_admin',
  'eq_ledger_clerk','eq_archive_clerk','eq_inventory_clerk','eq_transfer_clerk','eq_scrap_clerk',
  'eq_lab_teacher','eq_alumni','eq_lab_director','eq_approval_secretary',
  'eq_issuer','eq_return_checker','eq_overdue_officer','eq_damage_assessor',
  'eq_reporter','eq_vendor','eq_data_analyst','eq_supplier','eq_visitor'
);

DELETE rp FROM sys_role_permission rp
JOIN sys_role r ON r.id = rp.role_id
WHERE r.role_code IN (
  'eq_super_admin','eq_security_admin','eq_discipline','eq_category_admin',
  'eq_ledger_clerk','eq_archive_clerk','eq_inventory_clerk','eq_transfer_clerk','eq_scrap_clerk',
  'eq_lab_teacher','eq_alumni','eq_lab_director','eq_approval_secretary',
  'eq_issuer','eq_return_checker','eq_overdue_officer','eq_damage_assessor',
  'eq_reporter','eq_vendor','eq_data_analyst','eq_supplier','eq_visitor'
);

DELETE FROM sys_role_index WHERE role_code IN (
  'eq_super_admin','eq_security_admin','eq_discipline','eq_category_admin',
  'eq_ledger_clerk','eq_archive_clerk','eq_inventory_clerk','eq_transfer_clerk','eq_scrap_clerk',
  'eq_lab_teacher','eq_alumni','eq_lab_director','eq_approval_secretary',
  'eq_issuer','eq_return_checker','eq_overdue_officer','eq_damage_assessor',
  'eq_reporter','eq_vendor','eq_data_analyst','eq_supplier','eq_visitor'
);

DELETE FROM sys_depart_role_permission WHERE role_id IN (
  SELECT id FROM sys_role WHERE role_code IN (
    'eq_super_admin','eq_security_admin','eq_discipline','eq_category_admin',
    'eq_ledger_clerk','eq_archive_clerk','eq_inventory_clerk','eq_transfer_clerk','eq_scrap_clerk',
    'eq_lab_teacher','eq_alumni','eq_lab_director','eq_approval_secretary',
    'eq_issuer','eq_return_checker','eq_overdue_officer','eq_damage_assessor',
    'eq_reporter','eq_vendor','eq_data_analyst','eq_supplier','eq_visitor'
  )
);

DELETE FROM sys_depart_role WHERE role_code IN (
  'eq_super_admin','eq_security_admin','eq_discipline','eq_category_admin',
  'eq_ledger_clerk','eq_archive_clerk','eq_inventory_clerk','eq_transfer_clerk','eq_scrap_clerk',
  'eq_lab_teacher','eq_alumni','eq_lab_director','eq_approval_secretary',
  'eq_issuer','eq_return_checker','eq_overdue_officer','eq_damage_assessor',
  'eq_reporter','eq_vendor','eq_data_analyst','eq_supplier','eq_visitor'
);

DELETE FROM sys_role WHERE role_code IN (
  'eq_super_admin','eq_security_admin','eq_discipline','eq_category_admin',
  'eq_ledger_clerk','eq_archive_clerk','eq_inventory_clerk','eq_transfer_clerk','eq_scrap_clerk',
  'eq_lab_teacher','eq_alumni','eq_lab_director','eq_approval_secretary',
  'eq_issuer','eq_return_checker','eq_overdue_officer','eq_damage_assessor',
  'eq_reporter','eq_vendor','eq_data_analyst','eq_supplier','eq_visitor'
);

-- ---------- 5. 清理孤儿授权与孤儿用户角色绑定 ----------
DELETE rp FROM sys_role_permission rp
LEFT JOIN sys_role r ON r.id = rp.role_id
LEFT JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.id IS NULL OR p.id IS NULL;

DELETE ur FROM sys_user_role ur
LEFT JOIN sys_user u ON u.id = ur.user_id
LEFT JOIN sys_role r ON r.id = ur.role_id
WHERE u.id IS NULL OR r.id IS NULL;

-- ---------- 6. 校验输出 ----------
SELECT COUNT(*) AS role_count FROM sys_role;
SELECT COUNT(*) AS total_grants FROM sys_role_permission;
SELECT r.role_code, r.role_name, COUNT(rp.permission_id) AS perms
FROM sys_role r
LEFT JOIN sys_role_permission rp ON rp.role_id = r.id
GROUP BY r.id, r.role_code, r.role_name
ORDER BY perms DESC, r.role_code;
SELECT role_code, max_days, need_dept_approval, need_guarantor
FROM eq_role_rule
ORDER BY role_code;
