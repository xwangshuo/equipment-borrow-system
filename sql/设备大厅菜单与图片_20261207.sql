-- 设备借用与预约管理系统｜设备大厅菜单 + 演示设备图片
-- 适用数据库：jeecg-boot（MySQL 8.0）
-- 作用：
--   1) 在「设备管理」下新增「设备大厅」菜单，并授权给已有「设备台账」菜单的角色；
--   2) 为 12 台演示设备写入图片地址，图片文件位于 jeecgboot-vue3/public/equipment/。
-- 可重复执行；回滚语句见文件末尾注释。

USE `jeecg-boot`;

START TRANSACTION;

-- ---------- 1. 菜单：设备大厅（排在设备分类、设备台账之前） ----------
INSERT INTO sys_permission
  (id, parent_id, name, url, component, is_route, menu_type, perms_type, sort_no, always_show, icon, is_leaf,
   keep_alive, hidden, description, create_by, create_time, del_flag, rule_flag, status, internal_or_external)
VALUES
  ('PM_EQ_HALL', 'PM_EQ', '设备大厅', '/equipment-center/eqEquipmentHall', 'eqequipment/EqEquipmentHall', 1, 1, 1, 1.00, 0, NULL, 1,
   0, 0, '按图片浏览设备并发起借用申请', 'admin', NOW(), 0, 0, '1', 0)
ON DUPLICATE KEY UPDATE
  parent_id = VALUES(parent_id),
  name = VALUES(name),
  url = VALUES(url),
  component = VALUES(component),
  is_route = VALUES(is_route),
  menu_type = VALUES(menu_type),
  perms_type = VALUES(perms_type),
  sort_no = VALUES(sort_no),
  is_leaf = VALUES(is_leaf),
  hidden = VALUES(hidden),
  description = VALUES(description),
  del_flag = 0,
  status = '1';

-- 原有两项顺延一位（带条件，重复执行不会把顺序改乱）
UPDATE sys_permission SET sort_no = 2.00 WHERE id = '179636537605201' AND sort_no < 2;
UPDATE sys_permission SET sort_no = 3.00 WHERE id = '179636544951101' AND sort_no < 3;

-- ---------- 2. 授权：凡已有「设备台账」菜单的角色，都给「设备大厅」 ----------
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'PM_EQ_HALL', NOW()
FROM sys_role_permission rp
WHERE rp.permission_id = '179636544951101'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission x
    WHERE x.role_id = rp.role_id AND x.permission_id = 'PM_EQ_HALL'
  );

-- ---------- 3. 演示设备图片：文件名与设备编号一一对应 ----------
UPDATE eq_equipment SET image_url = '/equipment/SB-0001.jpg' WHERE equipment_code = 'SB-0001';
UPDATE eq_equipment SET image_url = '/equipment/SB-0002.jpg' WHERE equipment_code = 'SB-0002';
UPDATE eq_equipment SET image_url = '/equipment/SB-0003.jpg' WHERE equipment_code = 'SB-0003';
UPDATE eq_equipment SET image_url = '/equipment/SB-0004.jpg' WHERE equipment_code = 'SB-0004';
UPDATE eq_equipment SET image_url = '/equipment/SB-0005.jpg' WHERE equipment_code = 'SB-0005';
UPDATE eq_equipment SET image_url = '/equipment/SB-0006.jpg' WHERE equipment_code = 'SB-0006';
UPDATE eq_equipment SET image_url = '/equipment/SB-0007.jpg' WHERE equipment_code = 'SB-0007';
UPDATE eq_equipment SET image_url = '/equipment/SB-0008.jpg' WHERE equipment_code = 'SB-0008';
UPDATE eq_equipment SET image_url = '/equipment/SB-0009.jpg' WHERE equipment_code = 'SB-0009';
UPDATE eq_equipment SET image_url = '/equipment/SB-0010.jpg' WHERE equipment_code = 'SB-0010';
UPDATE eq_equipment SET image_url = '/equipment/SB-0011.jpg' WHERE equipment_code = 'SB-0011';
UPDATE eq_equipment SET image_url = '/equipment/SB-0012.jpg' WHERE equipment_code = 'SB-0012';

COMMIT;

-- 执行后核对：
-- SELECT id, name, url, component, sort_no FROM sys_permission WHERE parent_id = 'PM_EQ' ORDER BY sort_no;
-- SELECT COUNT(*) FROM sys_role_permission WHERE permission_id = 'PM_EQ_HALL';
-- SELECT equipment_code, equipment_name, image_url FROM eq_equipment ORDER BY equipment_code;

-- 回滚（需要撤销时执行）：
-- DELETE FROM sys_role_permission WHERE permission_id = 'PM_EQ_HALL';
-- DELETE FROM sys_permission WHERE id = 'PM_EQ_HALL';
-- UPDATE sys_permission SET sort_no = 1.00 WHERE id = '179636537605201';
-- UPDATE sys_permission SET sort_no = 2.00 WHERE id = '179636544951101';
-- UPDATE eq_equipment SET image_url = NULL WHERE equipment_code LIKE 'SB-%';
