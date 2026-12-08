-- ============================================================
-- 实验室资源共建共享平台 菜单与按钮权限
-- 在现有「设备管理 / 借用管理 / 维修与通知」三组基础上重构为：
--   资源中心（设备 + 场地 + 耗材）
--   业务办理（借用 + 场地预约 + 耗材领用）
--   资产运维（维修 + 调拨 + 报废 + 盘点 + 通知）
--   运营看板（数据大屏）
-- 执行：mysql -uroot -p jeecg-boot < 本文件
-- ============================================================

USE `jeecg-boot`;

-- ------------------------------------------------------------
-- 一、一级菜单改名（保留原 ID，不影响已授权角色）
-- ------------------------------------------------------------
UPDATE `sys_permission` SET name = '资源中心', sort_no = 1 WHERE id = 'PM_EQ';
UPDATE `sys_permission` SET name = '业务办理', sort_no = 2 WHERE id = 'PM_EQ_BORROW';
UPDATE `sys_permission` SET name = '资产运维', sort_no = 3 WHERE id = 'PM_EQ_SERVICE';

-- ------------------------------------------------------------
-- 二、二级菜单（页面）
-- ------------------------------------------------------------
INSERT INTO `sys_permission`
(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
('PM_EQ_ROOM_BOOK','PM_EQ','场地预约','/equipment-center/eqRoomBooking','eqbooking/EqBookingList',1,NULL,NULL,1,NULL,'0',4,1,NULL,1,0,0,0,'场地预约与日程','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_ROOM_LIST','PM_EQ','场地台账','/equipment-center/eqRoomList','eqroom/EqRoomList',1,NULL,NULL,1,NULL,'0',5,1,NULL,1,0,0,0,'实验室/机房/会议室台账','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_CONSUMABLE','PM_EQ','耗材库存','/equipment-center/eqConsumableList','eqconsumable/EqConsumableList',1,NULL,NULL,1,NULL,'0',6,1,NULL,1,0,0,0,'耗材台账与低库存预警','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_CONSUME','PM_EQ_BORROW','耗材领用','/borrow-center/eqConsumeRecordList','eqconsume/EqConsumeRecordList',1,NULL,NULL,1,NULL,'0',3,1,NULL,1,0,0,0,'耗材领用与发放','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_TRANSFER','PM_EQ_SERVICE','资产调拨','/service-center/eqTransferList','eqasset/EqTransferList',1,NULL,NULL,1,NULL,'0',2,1,NULL,1,0,0,0,'跨部门资产调拨','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_DISPOSAL','PM_EQ_SERVICE','资产报废','/service-center/eqDisposalList','eqasset/EqDisposalList',1,NULL,NULL,1,NULL,'0',3,1,NULL,1,0,0,0,'报废鉴定与处置','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_STOCKTAKE','PM_EQ_SERVICE','资产盘点','/service-center/eqStocktakeList','eqasset/EqStocktakeList',1,NULL,NULL,1,NULL,'0',4,1,NULL,1,0,0,0,'盘点任务与差异同步','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_BOARD','0','运营看板','/board-center','layouts/RouteView',1,NULL,NULL,0,NULL,'0',5,1,'ant-design:dashboard-outlined',0,0,0,0,'实验室资源数据看板','admin',NOW(),NULL,NULL,0,0,'1',0),
('PM_EQ_BOARD_MAIN','PM_EQ_BOARD','数据大屏','/board-center/eqBoard','eqboard/EqBoard',1,NULL,NULL,1,NULL,'0',1,1,NULL,1,0,0,0,'资源运营大屏','admin',NOW(),NULL,NULL,0,0,'1',0)
ON DUPLICATE KEY UPDATE
name = VALUES(name), url = VALUES(url), component = VALUES(component), sort_no = VALUES(sort_no),
parent_id = VALUES(parent_id), update_time = NOW();

-- 通知中心排序调到资产运维末尾
UPDATE `sys_permission` SET sort_no = 5 WHERE id = '179636543813701';

-- ------------------------------------------------------------
-- 三、按钮权限
-- ------------------------------------------------------------
INSERT INTO `sys_permission`
(id, parent_id, name, url, component, is_route, component_name, redirect, menu_type, perms, perms_type, sort_no, always_show, icon, is_leaf, keep_alive, hidden, hide_tab, description, create_by, create_time, update_by, update_time, del_flag, rule_flag, status, internal_or_external)
VALUES
-- 场地预约
('PB_RB_ADD','PM_EQ_ROOM_BOOK','提交预约','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_APPROVE','PM_EQ_ROOM_BOOK','审核预约','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:approve','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_CHECKIN','PM_EQ_ROOM_BOOK','签到','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:checkin','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_FINISH','PM_EQ_ROOM_BOOK','结束使用','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:finish','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_CANCEL','PM_EQ_ROOM_BOOK','取消预约','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:cancel','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_DEL','PM_EQ_ROOM_BOOK','删除','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:delete','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_DELBATCH','PM_EQ_ROOM_BOOK','批量删除','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:deleteBatch','0',16,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_EXPORT','PM_EQ_ROOM_BOOK','导出','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:exportXls','0',17,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_IMPORT','PM_EQ_ROOM_BOOK','导入','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:importExcel','0',18,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RB_ALL','PM_EQ_ROOM_BOOK','查看全部','',NULL,0,NULL,NULL,2,'eqbooking:eq_booking:manageAll','0',19,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
-- 场地台账
('PB_RM_ADD','PM_EQ_ROOM_LIST','新增场地','',NULL,0,NULL,NULL,2,'eqroom:eq_room:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RM_EDIT','PM_EQ_ROOM_LIST','编辑场地','',NULL,0,NULL,NULL,2,'eqroom:eq_room:edit','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RM_DEL','PM_EQ_ROOM_LIST','删除场地','',NULL,0,NULL,NULL,2,'eqroom:eq_room:delete','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RM_DELBATCH','PM_EQ_ROOM_LIST','批量删除','',NULL,0,NULL,NULL,2,'eqroom:eq_room:deleteBatch','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RM_EXPORT','PM_EQ_ROOM_LIST','导出','',NULL,0,NULL,NULL,2,'eqroom:eq_room:exportXls','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_RM_IMPORT','PM_EQ_ROOM_LIST','导入','',NULL,0,NULL,NULL,2,'eqroom:eq_room:importExcel','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
-- 耗材库存
('PB_CS_ADD','PM_EQ_CONSUMABLE','新增耗材','',NULL,0,NULL,NULL,2,'eqconsumable:eq_consumable:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CS_EDIT','PM_EQ_CONSUMABLE','编辑耗材','',NULL,0,NULL,NULL,2,'eqconsumable:eq_consumable:edit','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CS_DEL','PM_EQ_CONSUMABLE','删除耗材','',NULL,0,NULL,NULL,2,'eqconsumable:eq_consumable:delete','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CS_DELBATCH','PM_EQ_CONSUMABLE','批量删除','',NULL,0,NULL,NULL,2,'eqconsumable:eq_consumable:deleteBatch','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CS_EXPORT','PM_EQ_CONSUMABLE','导出','',NULL,0,NULL,NULL,2,'eqconsumable:eq_consumable:exportXls','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CS_IMPORT','PM_EQ_CONSUMABLE','导入','',NULL,0,NULL,NULL,2,'eqconsumable:eq_consumable:importExcel','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
-- 耗材领用
('PB_CR_ADD','PM_EQ_CONSUME','提交领用','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_ISSUE','PM_EQ_CONSUME','发放','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:issue','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_REJECT','PM_EQ_CONSUME','驳回','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:reject','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_RETURN','PM_EQ_CONSUME','退回','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:returnBack','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_DEL','PM_EQ_CONSUME','删除','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:delete','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_DELBATCH','PM_EQ_CONSUME','批量删除','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:deleteBatch','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_EXPORT','PM_EQ_CONSUME','导出','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:exportXls','0',16,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_IMPORT','PM_EQ_CONSUME','导入','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:importExcel','0',17,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_CR_ALL','PM_EQ_CONSUME','查看全部','',NULL,0,NULL,NULL,2,'eqconsume:eq_consume_record:manageAll','0',18,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
-- 调拨
('PB_TF_ADD','PM_EQ_TRANSFER','发起调拨','',NULL,0,NULL,NULL,2,'eqtransfer:eq_transfer:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_TF_APPROVE','PM_EQ_TRANSFER','审批','',NULL,0,NULL,NULL,2,'eqtransfer:eq_transfer:approve','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_TF_FINISH','PM_EQ_TRANSFER','经办完成','',NULL,0,NULL,NULL,2,'eqtransfer:eq_transfer:finish','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_TF_DEL','PM_EQ_TRANSFER','删除','',NULL,0,NULL,NULL,2,'eqtransfer:eq_transfer:delete','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_TF_DELBATCH','PM_EQ_TRANSFER','批量删除','',NULL,0,NULL,NULL,2,'eqtransfer:eq_transfer:deleteBatch','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_TF_EXPORT','PM_EQ_TRANSFER','导出','',NULL,0,NULL,NULL,2,'eqtransfer:eq_transfer:exportXls','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
-- 报废
('PB_DP_ADD','PM_EQ_DISPOSAL','申请报废','',NULL,0,NULL,NULL,2,'eqdisposal:eq_disposal:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_DP_APPRAISE','PM_EQ_DISPOSAL','技术鉴定','',NULL,0,NULL,NULL,2,'eqdisposal:eq_disposal:appraise','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_DP_DISPOSE','PM_EQ_DISPOSAL','处置','',NULL,0,NULL,NULL,2,'eqdisposal:eq_disposal:dispose','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_DP_DEL','PM_EQ_DISPOSAL','删除','',NULL,0,NULL,NULL,2,'eqdisposal:eq_disposal:delete','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_DP_DELBATCH','PM_EQ_DISPOSAL','批量删除','',NULL,0,NULL,NULL,2,'eqdisposal:eq_disposal:deleteBatch','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_DP_EXPORT','PM_EQ_DISPOSAL','导出','',NULL,0,NULL,NULL,2,'eqdisposal:eq_disposal:exportXls','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
-- 盘点
('PB_ST_ADD','PM_EQ_STOCKTAKE','新建盘点','',NULL,0,NULL,NULL,2,'eqstocktake:eq_stocktake:add','0',10,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_ST_RECORD','PM_EQ_STOCKTAKE','录入实盘','',NULL,0,NULL,NULL,2,'eqstocktake:eq_stocktake:record','0',11,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_ST_FINISH','PM_EQ_STOCKTAKE','完成盘点','',NULL,0,NULL,NULL,2,'eqstocktake:eq_stocktake:finish','0',12,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_ST_DEL','PM_EQ_STOCKTAKE','删除','',NULL,0,NULL,NULL,2,'eqstocktake:eq_stocktake:delete','0',13,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_ST_DELBATCH','PM_EQ_STOCKTAKE','批量删除','',NULL,0,NULL,NULL,2,'eqstocktake:eq_stocktake:deleteBatch','0',14,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0),
('PB_ST_EXPORT','PM_EQ_STOCKTAKE','导出','',NULL,0,NULL,NULL,2,'eqstocktake:eq_stocktake:exportXls','0',15,1,NULL,1,0,0,0,NULL,'admin',NOW(),NULL,NULL,0,0,'1',0)
ON DUPLICATE KEY UPDATE
name = VALUES(name), perms = VALUES(perms), parent_id = VALUES(parent_id), update_time = NOW();

-- ------------------------------------------------------------
-- 四、角色授权
-- ------------------------------------------------------------

-- 4.1 所有业务角色都能看到新菜单（数据范围由后端控制）
DELETE FROM `sys_role_permission` WHERE permission_id IN
('PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST','PM_EQ_CONSUMABLE','PM_EQ_CONSUME','PM_EQ_TRANSFER','PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE','PM_EQ_BOARD','PM_EQ_BOARD_MAIN');

INSERT INTO `sys_role_permission` (id, role_id, permission_id, operate_date)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(r.id, p.id, 'A')), 28)), r.id, p.id, NOW()
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN
('PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST','PM_EQ_CONSUMABLE','PM_EQ_CONSUME','PM_EQ_TRANSFER','PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE','PM_EQ_BOARD','PM_EQ_BOARD_MAIN')
WHERE r.id LIKE 'R%' OR r.id = 'f6817f48af4fb3af11b9e8bf182f618b';

-- 4.2 管理类角色：全部按钮权限
DELETE FROM `sys_role_permission` WHERE permission_id IN
(SELECT id FROM `sys_permission` WHERE parent_id IN
('PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST','PM_EQ_CONSUMABLE','PM_EQ_CONSUME','PM_EQ_TRANSFER','PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE'))
AND role_id IN ('R02','R04','R06','R23','R24','R27','R32','R35','R39');

INSERT INTO `sys_role_permission` (id, role_id, permission_id, operate_date)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(r.id, p.id, 'M')), 28)), r.id, p.id, NOW()
FROM `sys_role` r
JOIN `sys_permission` p ON p.parent_id IN
('PM_EQ_ROOM_BOOK','PM_EQ_ROOM_LIST','PM_EQ_CONSUMABLE','PM_EQ_CONSUME','PM_EQ_TRANSFER','PM_EQ_DISPOSAL','PM_EQ_STOCKTAKE')
WHERE r.id IN ('R02','R04','R06','R23','R24','R27','R32','R35','R39');

-- 4.3 借用人类角色：申请、签到、取消与本人结束
DELETE FROM `sys_role_permission` WHERE permission_id IN
('PB_RB_ADD','PB_RB_CHECKIN','PB_RB_FINISH','PB_RB_CANCEL','PB_CR_ADD','PB_TF_ADD','PB_DP_ADD')
AND role_id NOT IN ('R02','R04','R06','R23','R24','R27','R32','R35','R39');

INSERT INTO `sys_role_permission` (id, role_id, permission_id, operate_date)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(r.id, p.id, 'U')), 28)), r.id, p.id, NOW()
FROM `sys_role` r
JOIN `sys_permission` p ON p.id IN ('PB_RB_ADD','PB_RB_CHECKIN','PB_RB_FINISH','PB_RB_CANCEL','PB_CR_ADD','PB_TF_ADD','PB_DP_ADD')
WHERE r.id LIKE 'R%';

-- 4.4 统计与审计角色补导出权限
INSERT INTO `sys_role_permission` (id, role_id, permission_id, operate_date)
SELECT CONCAT('RP', LEFT(MD5(CONCAT(r.id, p.id, 'E')), 28)), r.id, p.id, NOW()
FROM `sys_role` r
JOIN `sys_permission` p ON p.perms IN ('eqbooking:eq_booking:exportXls','eqconsume:eq_consume_record:exportXls','eqtransfer:eq_transfer:exportXls','eqdisposal:eq_disposal:exportXls','eqstocktake:eq_stocktake:exportXls')
WHERE r.id IN ('R04','R39')
ON DUPLICATE KEY UPDATE operate_date = NOW();

-- 完成。重新登录后即可看到四个一级菜单与九个新页面。
