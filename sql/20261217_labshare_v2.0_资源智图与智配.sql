-- 2026-12-17 LabShare Platform v2.0 · 资源智图 + 智配方案 菜单与角色授权（增量、幂等）
-- 说明：在「资源中心 PM_EQ」下新增两个业务页：
--   PM_EQ_SMART  智配方案  /equipment-center/eqSmart  eqsmart/EqSmart
--   PM_EQ_ATLAS  资源智图  /equipment-center/eqAtlas  eqatlas/EqAtlas
-- 角色授权：所有已拥有「设备大厅 PM_EQ_HALL」的角色，同步获得这两个新页面。
-- 回滚：
--   DELETE FROM sys_role_permission WHERE permission_id IN ('PM_EQ_SMART','PM_EQ_ATLAS');
--   DELETE FROM sys_permission WHERE id IN ('PM_EQ_SMART','PM_EQ_ATLAS');

USE `jeecg-boot`;

INSERT INTO `sys_permission`
  (`id`, `parent_id`, `name`, `url`, `component`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`,
   `sort_no`, `always_show`, `icon`, `is_route`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`,
   `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
VALUES
  ('PM_EQ_SMART', 'PM_EQ', '智配方案', '/equipment-center/eqSmart', 'eqsmart/EqSmart', NULL, NULL, 1, NULL, '1',
   1.20, 0, 'ant-design:appstore-outlined', 1, 1, 0, 0, 0, '说需求，自动生成设备与场地组合方案',
   'admin', NOW(), 'admin', NOW(), 0, 0, '1', 0),
  ('PM_EQ_ATLAS', 'PM_EQ', '资源智图', '/equipment-center/eqAtlas', 'eqatlas/EqAtlas', NULL, NULL, 1, NULL, '1',
   1.30, 0, 'ant-design:bar-chart-outlined', 1, 1, 0, 0, 0, '楼宇楼层实验室资源实时态势图',
   'admin', NOW(), 'admin', NOW(), 0, 0, '1', 0)
ON DUPLICATE KEY UPDATE
  `parent_id` = VALUES(`parent_id`),
  `name` = VALUES(`name`),
  `url` = VALUES(`url`),
  `component` = VALUES(`component`),
  `menu_type` = VALUES(`menu_type`),
  `perms_type` = VALUES(`perms_type`),
  `sort_no` = VALUES(`sort_no`),
  `icon` = VALUES(`icon`),
  `is_route` = VALUES(`is_route`),
  `is_leaf` = VALUES(`is_leaf`),
  `hidden` = VALUES(`hidden`),
  `description` = VALUES(`description`),
  `update_by` = 'admin',
  `update_time` = NOW(),
  `del_flag` = 0,
  `status` = '1';

-- 角色授权：复制 PM_EQ_HALL 的授权范围（幂等，主键由角色+菜单确定性生成，长度 32）
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(src.`role_id`, 'PM_EQ_SMART')), 30)),
       src.`role_id`, 'PM_EQ_SMART', NULL, NOW(), NULL
FROM `sys_role_permission` src
WHERE src.`permission_id` = 'PM_EQ_HALL'
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` x
    WHERE x.`role_id` = src.`role_id` AND x.`permission_id` = 'PM_EQ_SMART'
  );

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(src.`role_id`, 'PM_EQ_ATLAS')), 30)),
       src.`role_id`, 'PM_EQ_ATLAS', NULL, NOW(), NULL
FROM `sys_role_permission` src
WHERE src.`permission_id` = 'PM_EQ_HALL'
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` x
    WHERE x.`role_id` = src.`role_id` AND x.`permission_id` = 'PM_EQ_ATLAS'
  );