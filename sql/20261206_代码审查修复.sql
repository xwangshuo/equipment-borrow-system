-- ============================================================
-- 设备借用系统 代码审查修复 数据库变更（一次性执行）
-- 适用：已按 `设备借用系统建表.sql` 初始化过的 jeecg-boot 库
-- 执行：Navicat 打开 jeecg-boot 库运行，或
--       mysql -uroot -proot -D jeecg-boot < 20261206_代码审查修复.sql
-- 说明：
--   1. 新增一级审批人字段，二级审批不再覆盖一级审批人；
--   2. 申请单号加唯一约束，防止并发/批量导入撞号；
--   3. 冲突查询补联合索引，通知表补 apply_id 索引；
--   4. 库存口径改为“在库可发放”，按 总数 - 在借数 重算；
--   5. 设备库存加 CHECK 约束，禁止可借数为负或超过总数。
-- ============================================================

USE `jeecg-boot`;

-- 1. 一级审批人字段 + 审批意见加长
ALTER TABLE `eq_apply`
  ADD COLUMN `first_approver` varchar(50) DEFAULT NULL COMMENT '一级审批人姓名' AFTER `approve_remark`,
  ADD COLUMN `first_approver_id` varchar(36) DEFAULT NULL COMMENT '一级审批人ID' AFTER `first_approver`,
  ADD COLUMN `first_approve_time` datetime DEFAULT NULL COMMENT '一级审批时间' AFTER `first_approver_id`,
  MODIFY COLUMN `approve_remark` varchar(1000) DEFAULT NULL COMMENT '审批意见';

-- 2. 单号唯一 + 冲突查询联合索引
ALTER TABLE `eq_apply` ADD UNIQUE KEY `uk_apply_no` (`apply_no`);
ALTER TABLE `eq_apply` ADD KEY `idx_apply_conflict` (`equipment_id`,`status`,`start_time`,`end_time`);

-- 3. 通知按申请去重时走索引
ALTER TABLE `eq_notice` ADD KEY `idx_notice_apply` (`apply_id`);

-- 4. 修正历史库存：正常设备 = 总数 - 在借数；维修/停用/报废设备为 0
UPDATE `eq_equipment` SET `total_num` = 1 WHERE `total_num` IS NULL OR `total_num` < 1;
UPDATE `eq_equipment` e
SET e.`available_num` = CASE
    WHEN e.`status` = '1' THEN GREATEST(
        e.`total_num` - IFNULL((
            SELECT SUM(a.`num`) FROM `eq_apply` a
            WHERE a.`equipment_id` = e.`id`
              AND a.`del_flag` = 0
              AND a.`status` IN ('3','5')
        ), 0), 0)
    ELSE 0
END;

-- 5. 库存上下限约束（MySQL 8.0.16+ 生效）
ALTER TABLE `eq_equipment`
  ADD CONSTRAINT `chk_eq_stock` CHECK (`available_num` >= 0 AND `available_num` <= `total_num`);

-- 完成。
