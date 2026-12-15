-- ============================================================
-- LabShare Platform 设计说明书核对修复（2026-12-10）
-- 内容：
--   1. eq_apply 增加担保人字段
--   2. 通知已读明细表 eq_notice_read
--   3. 系统监控下的“定时任务/日志”挂回系统管理
--   4. 一级菜单排序按设计调整，新增“统计报表”页
--   5. 按设计 2.1/2.2 重写 20 个业务角色的菜单/按钮授权
-- 执行前请先备份：mysqldump -uroot -p jeecg-boot > backup_before_fix_20261210.sql
-- ============================================================

USE `jeecg-boot`;

-- ------------------------------------------------------------
-- 1. 借用申请：校外人员/校友担保人
-- ------------------------------------------------------------
ALTER TABLE `eq_apply`
  ADD COLUMN `guarantor_name` VARCHAR(50) NULL COMMENT '担保人姓名（校外人员/校友必填）' AFTER `purpose`,
  ADD COLUMN `guarantor_phone` VARCHAR(20) NULL COMMENT '担保人手机号' AFTER `guarantor_name`,
  ADD COLUMN `guarantor_dept` VARCHAR(100) NULL COMMENT '担保人单位/院系' AFTER `guarantor_phone`;

-- ------------------------------------------------------------
-- 2. 通知已读明细：全员公告按人记录，才能统计已读率
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_notice_read` (
  `id` VARCHAR(36) NOT NULL COMMENT '主键',
  `notice_id` VARCHAR(36) NOT NULL COMMENT '通知ID',
  `user_id` VARCHAR(36) NOT NULL COMMENT '阅读人ID',
  `read_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notice_user` (`notice_id`, `user_id`),
  KEY `idx_notice` (`notice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知已读明细';

-- ------------------------------------------------------------
-- 3. 定时任务/日志挂回“系统管理”
-- ------------------------------------------------------------
UPDATE `sys_permission`
SET `parent_id` = 'd7d6e2e4e2934f2c9385a623fd98c6f3', `sort_no` = 6, `hidden` = 0, `del_flag` = 0
WHERE `id` = '1439488251473993730';

UPDATE `sys_permission`
SET `parent_id` = 'd7d6e2e4e2934f2c9385a623fd98c6f3', `sort_no` = 7, `hidden` = 0, `del_flag` = 0
WHERE `id` = '1439533711676973057';

-- ------------------------------------------------------------
-- 4. 一级菜单顺序：看板 → 智能助手 → 系统管理
-- ------------------------------------------------------------
UPDATE `sys_permission` SET `sort_no` = 4 WHERE `id` = 'PM_EQ_BOARD';
UPDATE `sys_permission` SET `sort_no` = 5 WHERE `id` = '3e346c1af2d211f1aabc005056c00001';
UPDATE `sys_permission` SET `sort_no` = 6 WHERE `id` = 'd7d6e2e4e2934f2c9385a623fd98c6f3';

-- ------------------------------------------------------------
-- 5. 统计报表页
-- ------------------------------------------------------------
INSERT INTO `sys_permission`
(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('PM_EQ_REPORT','PM_EQ_BOARD','统计报表','/board-center/eqReport','eqboard/EqReport',1,NULL,NULL,1,NULL,'0',2,1,NULL,1,0,0,0,'利用率、借用TOP10、维修费用报表','admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RPT_EXPORT','PM_EQ_REPORT','导出报表','',NULL,0,NULL,NULL,2,'eqreport:eq_report:export','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0)
ON DUPLICATE KEY UPDATE
name = VALUES(name), url = VALUES(url), component = VALUES(component), sort_no = VALUES(sort_no),
parent_id = VALUES(parent_id), update_time = NOW();

-- ------------------------------------------------------------
-- 6. 角色授权重写
-- ------------------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS `tmp_eq_grant`;
CREATE TEMPORARY TABLE `tmp_eq_grant` (
  `role_id` VARCHAR(32) NOT NULL,
  `perm_id` VARCHAR(64) NOT NULL,
  PRIMARY KEY (`role_id`, `perm_id`)
);

-- 6.1 所有业务角色：首页、设备大厅、看板、工作台、智能助手
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('89a94e08f2d711f1aabc005056c00001','PM_EQ_HALL','PM_EQ_BOARD','PM_EQ_BOARD_MAIN','9502685863ab87f0ad1134142788a385','3e346c1af2d211f1aabc005056c00001')
WHERE r.role_code LIKE 'eq\_%';

-- 系统管理员不参与业务，不看设备大厅
DELETE FROM `tmp_eq_grant` WHERE `role_id` = 'R02' AND `perm_id` = 'PM_EQ_HALL';

-- 6.2 借用类角色：场地预约、借用申请、借还记录、耗材领用、通知
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('PM_EQ','PM_EQ_ROOM_BOOK','179636546113801','179636542765401','PM_EQ_CONSUME','179636543813701')
WHERE r.role_code IN ('eq_student','eq_graduate','eq_teacher_applicant','eq_researcher','eq_external','eq_guest');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('eqbooking:eq_booking:add','eqbooking:eq_booking:cancel','eqbooking:eq_booking:checkin','eqbooking:eq_booking:finish',
 'eqapply:eq_apply:add','eqapply:eq_apply:edit','eqapply:eq_apply:cancel','eqapply:eq_apply:renew',
 'eqconsume:eq_consume_record:add')
WHERE r.role_code IN ('eq_student','eq_graduate','eq_teacher_applicant','eq_researcher','eq_external','eq_guest');

-- 6.3 审批类角色：借用申请、设备台账、通知；院系/设备处另见调拨
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN ('PM_EQ','PM_EQ_BORROW','179636546113801','179636544951101','179636543813701')
WHERE r.role_code IN ('eq_mentor','eq_dept_leader','eq_asset_office','eq_vice_president');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms = 'eqapply:eq_apply:approve'
WHERE r.role_code = 'eq_mentor';

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms = 'eqapply:eq_apply:approve2'
WHERE r.role_code IN ('eq_dept_leader','eq_asset_office');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms = 'eqapply:eq_apply:approveSpecial'
WHERE r.role_code = 'eq_vice_president';

-- 院系负责人、设备处审批人：调拨审批
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN ('PM_EQ_SERVICE','PM_EQ_TRANSFER')
WHERE r.role_code IN ('eq_dept_leader','eq_asset_office');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms = 'eqtransfer:eq_transfer:approve'
WHERE r.role_code IN ('eq_dept_leader','eq_asset_office');

-- 设备处审批人：统计报表只读
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id = 'PM_EQ_REPORT'
WHERE r.role_code = 'eq_asset_office';

-- 6.4 借还经办：保管员、实验室负责人
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('PM_EQ','PM_EQ_BORROW','PM_EQ_SERVICE','PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST','PM_EQ_CONSUMABLE',
 '179636546113801','179636542765401','PM_EQ_CONSUME','179636541206101','PM_EQ_TRANSFER',
 'PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE','179636543813701','179636544951101')
WHERE r.role_code IN ('eq_keeper','eq_lab_manager');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('eqbooking:eq_booking:checkin','eqbooking:eq_booking:finish',
 'eqapply:eq_apply:lend','eqapply:eq_apply:returnBack',
 'eqrecord:eq_record:add','eqrecord:eq_record:edit','eqrecord:eq_record:damage','eqrecord:eq_record:exportXls',
 'eqconsume:eq_consume_record:issue','eqconsume:eq_consume_record:reject','eqconsume:eq_consume_record:returnBack',
 'eqrepair:eq_repair:add','eqrepair:eq_repair:edit',
 'eqstocktake:eq_stocktake:record',
 'eqroom:eq_room:exportXls','eqconsumable:eq_consumable:exportXls','eqequipment:eq_equipment:exportXls',
 'eqtransfer:eq_transfer:exportXls','eqdisposal:eq_disposal:exportXls','eqstocktake:eq_stocktake:exportXls',
 'eqnotice:eq_notice:exportXls')
WHERE r.role_code IN ('eq_keeper','eq_lab_manager');

-- 实验室负责人：场地审核
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms = 'eqbooking:eq_booking:approve'
WHERE r.role_code = 'eq_lab_manager';

-- 6.5 维修类角色
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN ('PM_EQ','PM_EQ_SERVICE','179636541206101','179636544951101','179636543813701')
WHERE r.role_code IN ('eq_repair_dispatcher','eq_technician','eq_repair_checker');

-- 维修技术员：报废技术鉴定入口
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id = 'PM_EQ_DISPOSAL'
WHERE r.role_code = 'eq_technician';

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('eqrepair:eq_repair:add','eqrepair:eq_repair:edit','eqrepair:eq_repair:dispatch','eqrepair:eq_repair:exportXls')
WHERE r.role_code = 'eq_repair_dispatcher';

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN ('eqrepair:eq_repair:handle','eqrepair:eq_repair:exportXls','eqdisposal:eq_disposal:appraise')
WHERE r.role_code = 'eq_technician';

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN ('eqrepair:eq_repair:check','eqrepair:eq_repair:exportXls')
WHERE r.role_code = 'eq_repair_checker';

-- 6.6 设备管理员：台账维护 + 调拨/报废/盘点经办，不含借用审批/借出/发放
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('PM_EQ','PM_EQ_BORROW','PM_EQ_SERVICE','179636537605201','179636544951101','PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST',
 'PM_EQ_CONSUMABLE','179636546113801','179636542765401','PM_EQ_CONSUME','179636541206101','PM_EQ_TRANSFER',
 'PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE','179636543813701','PM_EQ_REPORT')
WHERE r.role_code = 'eq_asset_manager';

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('equipment:eq_category:add','equipment:eq_category:edit','equipment:eq_category:delete','equipment:eq_category:deleteBatch','equipment:eq_category:exportXls','equipment:eq_category:importExcel',
 'eqequipment:eq_equipment:add','eqequipment:eq_equipment:edit','eqequipment:eq_equipment:delete','eqequipment:eq_equipment:deleteBatch','eqequipment:eq_equipment:exportXls','eqequipment:eq_equipment:importExcel','eqequipment:eq_equipment:check','eqequipment:eq_equipment:scrap','eqequipment:eq_equipment:transfer',
 'eqroom:eq_room:add','eqroom:eq_room:edit','eqroom:eq_room:delete','eqroom:eq_room:deleteBatch','eqroom:eq_room:exportXls','eqroom:eq_room:importExcel',
 'eqbooking:eq_booking:manageAll','eqbooking:eq_booking:exportXls',
 'eqconsumable:eq_consumable:add','eqconsumable:eq_consumable:edit','eqconsumable:eq_consumable:delete','eqconsumable:eq_consumable:deleteBatch','eqconsumable:eq_consumable:exportXls','eqconsumable:eq_consumable:importExcel',
 'eqapply:eq_apply:manageAll','eqapply:eq_apply:exportXls',
 'eqrecord:eq_record:exportXls','eqconsume:eq_consume_record:exportXls',
 'eqrepair:eq_repair:add','eqrepair:eq_repair:edit','eqrepair:eq_repair:exportXls',
 'eqtransfer:eq_transfer:add','eqtransfer:eq_transfer:finish','eqtransfer:eq_transfer:exportXls',
 'eqdisposal:eq_disposal:add','eqdisposal:eq_disposal:dispose','eqdisposal:eq_disposal:exportXls',
 'eqstocktake:eq_stocktake:add','eqstocktake:eq_stocktake:record','eqstocktake:eq_stocktake:finish','eqstocktake:eq_stocktake:exportXls',
 'eqnotice:eq_notice:exportXls','eqreport:eq_report:export')
WHERE r.role_code = 'eq_asset_manager';

-- 6.7 审计员/统计报表员：全校只读 + 导出；审计员额外可做账实核对（新建/录入/完成盘点）
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('PM_EQ','PM_EQ_BORROW','PM_EQ_SERVICE','179636537605201','179636544951101','PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST',
 'PM_EQ_CONSUMABLE','179636546113801','179636542765401','PM_EQ_CONSUME','179636541206101','PM_EQ_TRANSFER',
 'PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE','179636543813701','PM_EQ_REPORT')
WHERE r.role_code IN ('eq_auditor','eq_statistician');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('equipment:eq_category:exportXls','eqequipment:eq_equipment:exportXls','eqroom:eq_room:exportXls',
 'eqconsumable:eq_consumable:exportXls','eqbooking:eq_booking:exportXls','eqapply:eq_apply:exportXls',
 'eqrecord:eq_record:exportXls','eqconsume:eq_consume_record:exportXls','eqrepair:eq_repair:exportXls',
 'eqtransfer:eq_transfer:exportXls','eqdisposal:eq_disposal:exportXls','eqstocktake:eq_stocktake:exportXls',
 'eqnotice:eq_notice:exportXls','eqreport:eq_report:export')
WHERE r.role_code IN ('eq_auditor','eq_statistician');

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('eqstocktake:eq_stocktake:add','eqstocktake:eq_stocktake:record','eqstocktake:eq_stocktake:finish')
WHERE r.role_code = 'eq_auditor';

-- 6.8 通知管理员：通知中心全部按钮
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN ('PM_EQ','PM_EQ_SERVICE','PM_EQ_HALL','179636543813701')
WHERE r.role_code = 'eq_notice_admin';

INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN
('eqnotice:eq_notice:add','eqnotice:eq_notice:edit','eqnotice:eq_notice:delete','eqnotice:eq_notice:deleteBatch',
 'eqnotice:eq_notice:send','eqnotice:eq_notice:exportXls','eqnotice:eq_notice:importExcel')
WHERE r.role_code = 'eq_notice_admin';

-- 6.9 系统管理员：不参与业务，保留首页/看板/助手 + 系统管理
INSERT IGNORE INTO `tmp_eq_grant`
SELECT r.id, p.id
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('89a94e08f2d711f1aabc005056c00001','PM_EQ_BOARD','PM_EQ_BOARD_MAIN','9502685863ab87f0ad1134142788a385','3e346c1af2d211f1aabc005056c00001',
 '1439488251473993730','1439533711676973057')
WHERE r.role_code = 'eq_sys_admin';

-- 6.10 清理并写入
DELETE rp FROM `sys_role_permission` rp
JOIN `sys_permission` p ON p.id = rp.permission_id
WHERE rp.role_id LIKE 'R%'
  AND (p.id IN
       ('89a94e08f2d711f1aabc005056c00001','PM_EQ_HALL','179636537605201','179636544951101','PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST',
        'PM_EQ_CONSUMABLE','PM_EQ_BOARD','PM_EQ_BOARD_MAIN','9502685863ab87f0ad1134142788a385','179636546113801',
        '179636542765401','PM_EQ_CONSUME','179636541206101','PM_EQ_TRANSFER','PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE',
        '179636543813701','PM_EQ_REPORT','3e346c1af2d211f1aabc005056c00001')
    OR p.parent_id IN
       ('179636537605201','179636544951101','PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST','PM_EQ_CONSUMABLE','179636546113801',
        '179636542765401','PM_EQ_CONSUME','179636541206101','PM_EQ_TRANSFER','PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE',
        '179636543813701','PM_EQ_REPORT'));

DELETE FROM `sys_role_permission`
WHERE `role_id` = 'R02' AND `permission_id` IN ('PM_EQ','PM_EQ_BORROW','PM_EQ_SERVICE');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `operate_date`)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(g.role_id, g.perm_id)), 30)), g.role_id, g.perm_id, NOW()
FROM `tmp_eq_grant` g
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_role_permission` rp WHERE rp.role_id = g.role_id AND rp.permission_id = g.perm_id
);

-- 6.11 清掉没有子页面的空目录，避免“看得见模块、点进去空白”
DELETE FROM `sys_role_permission`
WHERE `permission_id` = 'PM_EQ_SERVICE'
  AND `role_id` IN ('R13','R14','R15','R16','R18','R19','R21','R25');

DELETE FROM `sys_role_permission`
WHERE `permission_id` = 'PM_EQ_BORROW'
  AND `role_id` IN ('R34','R35','R37','R38');

DROP TEMPORARY TABLE IF EXISTS `tmp_eq_grant`;

-- 完成。重新登录后生效。
