-- =============================================================
-- 2026-12-08 交付整改补丁（可重复执行）
-- 对应整改项：
--   1) P1-6 续借角色规则：eq_role_rule 增加 allow_renew，临时借用人禁止续借；
--   2) 说明：设备编号唯一性由应用层新增/编辑/导入三处统一校验；
--      历史库若已存在重复编号，请先用下面的查重语句人工合并，再补唯一索引。
-- 执行方式：mysql -uroot -p jeecg-boot < 20261208_续借与数据范围修复.sql
-- =============================================================

-- ---------- 1. eq_role_rule 增加 allow_renew（存在则跳过） ----------
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'eq_role_rule' AND column_name = 'allow_renew'
);
SET @ddl = IF(@col_exists = 0,
  'ALTER TABLE eq_role_rule ADD COLUMN allow_renew tinyint NOT NULL DEFAULT 1 COMMENT ''是否允许续借：1允许 0不允许'' AFTER need_guarantor',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------- 2. 临时借用人不可续借（与《角色与权限设计》一致） ----------
UPDATE eq_role_rule SET allow_renew = 0 WHERE role_code = 'eq_guest';
UPDATE eq_role_rule SET allow_renew = 1 WHERE role_code IN ('eq_student','eq_graduate','eq_teacher_applicant','eq_researcher','eq_external');

-- ---------- 3. 设备编号查重（有结果说明存在重复，需要人工合并后再加唯一索引） ----------
SELECT equipment_code, COUNT(*) AS duplicate_count
FROM eq_equipment
WHERE del_flag = 0
GROUP BY equipment_code
HAVING COUNT(*) > 1;

-- 可选：确认无重复后再执行唯一索引（逻辑删除的记录仍占用编号，删除后重录请换新编号）
-- ALTER TABLE eq_equipment ADD UNIQUE KEY uk_equipment_code (equipment_code);
