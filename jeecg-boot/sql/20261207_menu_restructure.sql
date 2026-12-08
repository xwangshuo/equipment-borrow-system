USE `jeecg-boot`;

START TRANSACTION;

-- 1. 新增两个顶级分组
INSERT INTO sys_permission
(id, parent_id, name, url, component, is_route, redirect, menu_type, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, description, create_by, create_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('PM_EQ_BORROW', NULL, '借用管理', '/borrow-center', 'layouts/RouteView', 1, NULL, 0, '0', 3.00, 0, 'ant-design:swap-outlined', 0, 0, 0, '设备借用申请与借还流水', 'admin', NOW(), 0, 0, '1', 0),
('PM_EQ_SERVICE', NULL, '维修与通知', '/service-center', 'layouts/RouteView', 1, NULL, 0, '0', 4.00, 0, 'ant-design:tool-outlined', 0, 0, 0, '设备维修记录与通知公告', 'admin', NOW(), 0, 0, '1', 0);

-- 设备管理默认落到全员可见的设备台账，避免学生等角色落到无权的设备分类
UPDATE sys_permission SET redirect = '/equipment-center/eqEquipmentList' WHERE id = 'PM_EQ';

-- 2. 调整业务菜单归属与地址
UPDATE sys_permission SET parent_id = 'PM_EQ_BORROW', url = '/borrow-center/eqApplyList', sort_no = 1 WHERE id = '179636546113801';
UPDATE sys_permission SET parent_id = 'PM_EQ_BORROW', url = '/borrow-center/eqRecordList', sort_no = 2 WHERE id = '179636542765401';
UPDATE sys_permission SET parent_id = 'PM_EQ_SERVICE', url = '/service-center/eqRepairList', sort_no = 1 WHERE id = '179636541206101';
UPDATE sys_permission SET parent_id = 'PM_EQ_SERVICE', url = '/service-center/eqNoticeList', sort_no = 2 WHERE id = '179636543813701';

-- 3. 顶级菜单排序：首页 1 / 设备管理 2 / 借用管理 3 / 维修与通知 4 / 系统管理 5
UPDATE sys_permission SET sort_no = 2 WHERE id = 'PM_EQ';
UPDATE sys_permission SET sort_no = 5 WHERE id = 'd7d6e2e4e2934f2c9385a623fd98c6f3';

-- 4. 系统管理只保留 6 项：用户 / 角色 / 部门 / 字典 / 通知公告 / 菜单
UPDATE sys_permission SET sort_no = 1 WHERE id = '3f915b2769fc80648e92d04e84ca059d';
UPDATE sys_permission SET sort_no = 2 WHERE id = '190c2b43bec6a5f7a4194a85db67d96a';
UPDATE sys_permission SET sort_no = 3 WHERE id = '45c966826eeff4c99b8f8ebfe74511fc';
UPDATE sys_permission SET sort_no = 4 WHERE id = '1438782641187074050';
UPDATE sys_permission SET sort_no = 5 WHERE id = '1438782851980210178';
UPDATE sys_permission SET sort_no = 6 WHERE id = '1170592628746878978';

UPDATE sys_permission SET hidden = 1
WHERE id IN (
  '1939572818833301506',
  '177217757493801',
  '5c2f42277948043026b7a14692456828',
  '1701575168519839746',
  '1438469604861403137',
  '1280350452934307841',
  '1668174661456171010',
  '1438782530717495298',
  '1629109281748291586',
  '1455735714507472898'
);

-- 5. 给拥有被移动子菜单的角色补父级授权
DROP TEMPORARY TABLE IF EXISTS tmp_borrow_roles;
CREATE TEMPORARY TABLE tmp_borrow_roles AS
SELECT DISTINCT rp.role_id
FROM sys_role_permission rp
WHERE rp.permission_id IN ('179636546113801', '179636542765401')
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission x
    WHERE x.role_id = rp.role_id AND x.permission_id = 'PM_EQ_BORROW'
  );

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), role_id, 'PM_EQ_BORROW', NOW() FROM tmp_borrow_roles;

DROP TEMPORARY TABLE IF EXISTS tmp_service_roles;
CREATE TEMPORARY TABLE tmp_service_roles AS
SELECT DISTINCT rp.role_id
FROM sys_role_permission rp
WHERE rp.permission_id IN ('179636541206101', '179636543813701')
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission x
    WHERE x.role_id = rp.role_id AND x.permission_id = 'PM_EQ_SERVICE'
  );

INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), role_id, 'PM_EQ_SERVICE', NOW() FROM tmp_service_roles;

COMMIT;
