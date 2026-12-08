-- 设备借用与预约管理系统｜答辩演示数据
-- 适用数据库：jeecg-boot（MySQL 8.0）
-- 说明：只覆盖演示数据 id；可重复执行。执行前请确认当前业务表结构与本脚本一致。
-- 数据设计目标：覆盖待审批、已通过、已驳回、已借出、已归还、已超期、待二级审批、已取消八种状态，
-- 并让设备库存、借还流水、维修记录、超期通知互相对得上，首页统计不再为空。

START TRANSACTION;

-- ---------- 1. 设备分类 ----------
INSERT INTO eq_category
  (id, category_name, category_code, sort_no, remark, create_by, create_time, update_by, update_time, sys_org_code, del_flag)
VALUES
  ('cate-001', '计算机类', 'COMP', 1, '台式机、笔记本、开发板等计算设备', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('cate-002', '电子仪器', 'ELEC', 2, '示波器、万用表等测量仪器', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('cate-003', '网络设备', 'NET', 3, '交换机、路由器、无线 AP', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('cate-004', '多媒体设备', 'MEDIA', 4, '投影仪、电子白板等教室设备', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('cate-005', '实验工具', 'TOOL', 5, '3D 打印机、焊接台等实验工具', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('cate-006', '办公设备', 'OFFICE', 6, '打印机、扫描仪等办公设备', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0)
ON DUPLICATE KEY UPDATE
  category_name = VALUES(category_name),
  category_code = VALUES(category_code),
  sort_no = VALUES(sort_no),
  remark = VALUES(remark),
  update_time = NOW();

-- ---------- 2. 设备台账 ----------
INSERT INTO eq_equipment
  (id, equipment_code, equipment_name, category_id, model, spec, location, total_num, available_num, status,
   purchase_date, keeper, image_url, remark, create_by, create_time, update_by, update_time, sys_org_code, del_flag)
VALUES
  ('eq-001', 'SB-0001', '联想台式机', 'cate-001', 'ThinkCentre M720', 'i5-9500 / 8G / 256G', '实验楼 A301', 10, 8, '1', '2023-09-01', '保管员', '/equipment/SB-0001.jpg', '公共机房教学用机', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-002', 'SB-0002', '数字示波器', 'cate-002', 'Tektronix TBS1102', '100MHz / 双通道', '实验楼 B202', 5, 4, '1', '2022-03-15', '保管员', '/equipment/SB-0002.jpg', '信号与系统实验常用', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-003', 'SB-0003', '华为交换机', 'cate-003', 'S5735-L24T4S', '24 口千兆', '网络机房 101', 3, 3, '1', '2023-06-10', '保管员', '/equipment/SB-0003.jpg', '网络工程课程实验', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-004', 'SB-0004', '爱普生投影仪', 'cate-004', 'CB-X06', '3600 流明', '多媒体教室 A305', 2, 1, '1', '2021-09-01', '保管员', '/equipment/SB-0004.jpg', '社团活动与课程展示', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-005', 'SB-0005', '惠普激光打印机', 'cate-006', 'HP M405dn', 'A4 黑白双面', '办公室 B101', 4, 3, '1', '2022-11-20', '保管员', '/equipment/SB-0005.jpg', '行政办公打印', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-006', 'SB-0006', '数字万用表', 'cate-002', 'Fluke 17B+', '真有效值', '实验楼 B203', 8, 7, '2', '2023-04-12', '保管员', '/equipment/SB-0006.jpg', '维修中，暂停借出', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-007', 'SB-0007', '树莓派实验套件', 'cate-001', 'Raspberry Pi 4B', '4GB / 套件', '创客实验室 A306', 12, 10, '1', '2024-03-01', '保管员', '/equipment/SB-0007.jpg', '物联网与嵌入式实验', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-008', 'SB-0008', '无线 AP', 'cate-003', 'H3C WA6320', '双频千兆', '实训楼走廊', 6, 6, '1', '2024-05-15', '保管员', '/equipment/SB-0008.jpg', '临时网络覆盖', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-009', 'SB-0009', '3D 打印机', 'cate-005', 'Creality Ender-3 V2', '220×220×250mm', '创客实验室 A306', 2, 0, '2', '2023-10-08', '保管员', '/equipment/SB-0009.jpg', '喷头故障，维修中', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-010', 'SB-0010', '佳能扫描仪', 'cate-006', 'Canon 2000F', '平板式', '办公室 B101', 3, 3, '1', '2021-05-20', '保管员', '/equipment/SB-0010.jpg', '论文与档案扫描', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-011', 'SB-0011', '戴尔服务器', 'cate-003', 'PowerEdge R740', '2U 机架式', '数据中心机房', 1, 1, '1', '2022-07-01', '保管员', '/equipment/SB-0011.jpg', '大数据课程实验', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0),
  ('eq-012', 'SB-0012', '希沃电子白板', 'cate-004', 'MC75', '75 英寸', '多媒体教室 A308', 2, 2, '1', '2023-12-01', '保管员', '/equipment/SB-0012.jpg', '会议与公开课使用', 'eqadmin', NOW(), 'eqadmin', NOW(), 'A01A03', 0)
ON DUPLICATE KEY UPDATE
  equipment_name = VALUES(equipment_name),
  category_id = VALUES(category_id),
  model = VALUES(model),
  spec = VALUES(spec),
  location = VALUES(location),
  total_num = VALUES(total_num),
  available_num = VALUES(available_num),
  status = VALUES(status),
  purchase_date = VALUES(purchase_date),
  keeper = VALUES(keeper),
  image_url = VALUES(image_url),
  remark = VALUES(remark),
  update_time = NOW();

-- ---------- 3. 借用申请（覆盖八种状态） ----------
DELETE FROM eq_apply WHERE id LIKE 'demo-apply-%';
INSERT INTO eq_apply
  (id, apply_no, applicant_id, applicant_name, equipment_id, equipment_name, num, start_time, end_time, purpose,
   status, approver, approve_time, approve_remark, create_by, create_time, update_by, update_time, sys_org_code, del_flag)
VALUES
  ('demo-apply-01', 'JY20261206001', 'U_EQSTUDENT', '学生', 'eq-003', '华为交换机', 1, '2026-12-08 09:00:00', '2026-12-09 18:00:00', '网络工程课程实验', '0', NULL, NULL, NULL, 'eqstudent', '2026-12-05 09:10:00', 'eqstudent', '2026-12-05 09:10:00', 'A01A03', 0),
  ('demo-apply-02', 'JY20261206002', 'U_EQGUEST', '临时借用人', 'eq-008', '无线 AP', 2, '2026-12-10 09:00:00', '2026-12-12 18:00:00', '实训室无线覆盖测试', '0', NULL, NULL, NULL, 'eqguest', '2026-12-05 10:20:00', 'eqguest', '2026-12-05 10:20:00', 'A01A03', 0),
  ('demo-apply-03', 'JY20261205003', 'U_EQSTUDENT', '学生', 'eq-010', '佳能扫描仪', 1, '2026-12-07 09:00:00', '2026-12-07 17:00:00', '毕业论文资料扫描', '1', '审批教师', '2026-12-05 10:20:00', '同意借用，请按时归还', 'eqstudent', '2026-12-04 16:30:00', 'eqteacher', '2026-12-05 10:20:00', 'A01A03', 0),
  ('demo-apply-04', 'JY20261205004', 'U_EQGUEST', '临时借用人', 'eq-005', '惠普激光打印机', 1, '2026-12-08 09:00:00', '2026-12-15 18:00:00', '个人资料打印', '2', '审批教师', '2026-12-05 11:00:00', '个人用途不属于设备借用范围', 'eqguest', '2026-12-04 17:00:00', 'eqteacher', '2026-12-05 11:00:00', 'A01A03', 0),
  ('demo-apply-05', 'JY20261204005', 'U_EQSTUDENT', '学生', 'eq-001', '联想台式机', 1, '2026-12-05 09:00:00', '2026-12-08 18:00:00', '数据结构课程设计', '3', '审批教师', '2026-12-04 15:00:00', '同意借用', 'eqstudent', '2026-12-03 14:10:00', 'eqteacher', '2026-12-04 15:00:00', 'A01A03', 0),
  ('demo-apply-06', 'JY20261205006', 'U_EQSTUDENT', '学生', 'eq-004', '爱普生投影仪', 1, '2026-12-06 09:00:00', '2026-12-07 18:00:00', '社团路演', '3', '审批教师', '2026-12-05 09:00:00', '同意借用', 'eqstudent', '2026-12-04 18:10:00', 'eqteacher', '2026-12-05 09:00:00', 'A01A03', 0),
  ('demo-apply-07', 'JY20261204007', 'U_EQGUEST', '临时借用人', 'eq-007', '树莓派实验套件', 2, '2026-12-05 14:00:00', '2026-12-09 18:00:00', '物联网综合实验', '3', '审批教师', '2026-12-05 09:30:00', '同意借用', 'eqguest', '2026-12-04 09:40:00', 'eqteacher', '2026-12-05 09:30:00', 'A01A03', 0),
  ('demo-apply-08', 'JY20261127008', 'U_EQSTUDENT', '学生', 'eq-002', '数字示波器', 1, '2026-11-28 09:00:00', '2026-12-02 18:00:00', '信号与系统实验', '4', '审批教师', '2026-11-27 14:00:00', '同意借用', 'eqstudent', '2026-11-26 16:20:00', 'eqkeeper', '2026-12-02 17:40:00', 'A01A03', 0),
  ('demo-apply-09', 'JY20261119009', 'U_EQSTUDENT', '学生', 'eq-001', '联想台式机', 1, '2026-11-20 09:00:00', '2026-11-27 18:00:00', '课程设计答辩准备', '5', '审批教师', '2026-11-19 11:00:00', '同意借用', 'eqstudent', '2026-11-18 15:00:00', 'eqkeeper', '2026-11-28 08:00:00', 'A01A03', 0),
  ('demo-apply-10', 'JY20261124010', 'U_EQGUEST', '临时借用人', 'eq-002', '数字示波器', 1, '2026-11-25 09:00:00', '2026-12-02 18:00:00', '电子竞赛调试', '5', '审批教师', '2026-11-24 16:00:00', '同意借用', 'eqguest', '2026-11-23 10:30:00', 'eqkeeper', '2026-12-03 08:00:00', 'A01A03', 0),
  ('demo-apply-11', 'JY20261125011', 'U_EQSTUDENT', '学生', 'eq-007', '树莓派实验套件', 1, '2026-11-26 09:00:00', '2026-12-03 18:00:00', '嵌入式课程实验', '5', '审批教师', '2026-11-25 10:00:00', '同意借用', 'eqstudent', '2026-11-24 17:00:00', 'eqkeeper', '2026-12-04 08:00:00', 'A01A03', 0),
  ('demo-apply-12', 'JY20261205012', 'U_EQTEACHER', '审批教师', 'eq-011', '戴尔服务器', 1, '2026-12-10 09:00:00', '2026-12-18 18:00:00', '大数据课程集群实验（8 天）', '6', '实验室负责人', '2026-12-05 16:00:00', '借用超过 7 天，转院系负责人二级审批', 'eqteacher', '2026-12-05 09:30:00', 'eqteacher', '2026-12-05 16:00:00', 'A01A03', 0),
  ('demo-apply-13', 'JY20261205013', 'U_EQGUEST', '临时借用人', 'eq-012', '希沃电子白板', 1, '2026-12-09 09:00:00', '2026-12-10 18:00:00', '临时会议使用', '7', NULL, NULL, '申请人主动取消', 'eqguest', '2026-12-05 11:30:00', 'eqguest', '2026-12-05 12:00:00', 'A01A03', 0);

-- ---------- 4. 借还流水（与库存、状态对应） ----------
DELETE FROM eq_record WHERE id LIKE 'demo-record-%';
INSERT INTO eq_record
  (id, apply_id, equipment_id, borrow_time, return_time, is_overdue, damage_desc, operator,
   create_by, create_time, update_by, update_time, sys_org_code, del_flag)
VALUES
  ('demo-record-01', 'demo-apply-05', 'eq-001', '2026-12-05 09:10:00', NULL, '0', NULL, '保管员', 'eqkeeper', '2026-12-05 09:10:00', 'eqkeeper', '2026-12-05 09:10:00', 'A01A03', 0),
  ('demo-record-02', 'demo-apply-06', 'eq-004', '2026-12-06 09:05:00', NULL, '0', NULL, '保管员', 'eqkeeper', '2026-12-06 09:05:00', 'eqkeeper', '2026-12-06 09:05:00', 'A01A03', 0),
  ('demo-record-03', 'demo-apply-07', 'eq-007', '2026-12-05 14:10:00', NULL, '0', NULL, '保管员', 'eqkeeper', '2026-12-05 14:10:00', 'eqkeeper', '2026-12-05 14:10:00', 'A01A03', 0),
  ('demo-record-04', 'demo-apply-09', 'eq-001', '2026-11-20 09:05:00', NULL, '1', NULL, '保管员', 'eqkeeper', '2026-11-20 09:05:00', 'eqkeeper', '2026-11-28 08:00:00', 'A01A03', 0),
  ('demo-record-05', 'demo-apply-10', 'eq-002', '2026-11-25 09:10:00', NULL, '1', NULL, '保管员', 'eqkeeper', '2026-11-25 09:10:00', 'eqkeeper', '2026-12-03 08:00:00', 'A01A03', 0),
  ('demo-record-06', 'demo-apply-11', 'eq-007', '2026-11-26 09:05:00', NULL, '1', NULL, '保管员', 'eqkeeper', '2026-11-26 09:05:00', 'eqkeeper', '2026-12-04 08:00:00', 'A01A03', 0),
  ('demo-record-07', 'demo-apply-08', 'eq-002', '2026-11-28 09:10:00', '2026-12-02 17:40:00', '0', '探头轻微磨损，已提醒借用人', '保管员', 'eqkeeper', '2026-11-28 09:10:00', 'eqkeeper', '2026-12-02 17:40:00', 'A01A03', 0);

-- ---------- 5. 维修记录 ----------
DELETE FROM eq_repair WHERE id LIKE 'demo-repair-%';
INSERT INTO eq_repair
  (id, equipment_id, repair_date, fault_desc, cost, status, handler, finish_time,
   create_by, create_time, update_by, update_time, sys_org_code, del_flag)
VALUES
  ('demo-repair-01', 'eq-009', '2026-12-04', '喷头堵塞，平台调平失败，需更换喷头组件', 0.00, '0', '维修技术员', NULL, 'eqtech', '2026-12-04 10:00:00', 'eqtech', '2026-12-04 10:00:00', 'A01A03', 0),
  ('demo-repair-02', 'eq-006', '2026-12-03', '电流档测量偏差，需返厂校准', 0.00, '0', '维修技术员', NULL, 'eqtech', '2026-12-03 15:00:00', 'eqtech', '2026-12-03 15:00:00', 'A01A03', 0),
  ('demo-repair-03', 'eq-002', '2026-11-15', '通道 2 基线漂移，更换探头并校准', 280.00, '1', '维修技术员', '2026-11-18 16:00:00', 'eqtech', '2026-11-15 09:00:00', 'eqtech', '2026-11-18 16:00:00', 'A01A03', 0),
  ('demo-repair-04', 'eq-011', '2026-11-01', '电源模块告警，更换冗余电源', 1200.00, '1', '维修技术员', '2026-11-03 11:30:00', 'eqtech', '2026-11-01 10:00:00', 'eqtech', '2026-11-03 11:30:00', 'A01A03', 0);

-- ---------- 6. 通知中心 ----------
DELETE FROM eq_notice WHERE id LIKE 'demo-notice-%';
INSERT INTO eq_notice
  (id, apply_id, user_id, title, content, is_read,
   create_by, create_time, update_by, update_time, sys_org_code, del_flag)
VALUES
  ('demo-notice-01', 'demo-apply-09', 'U_EQSTUDENT', '设备借用已超期', '您借用的【联想台式机】应于 2026-11-27 18:00 归还，目前已超期，请尽快归还并联系保管员。', '0', 'eqadmin', '2026-12-04 08:00:00', 'eqadmin', '2026-12-04 08:00:00', 'A01A03', 0),
  ('demo-notice-02', 'demo-apply-10', 'U_EQGUEST', '设备借用已超期', '您借用的【数字示波器】应于 2026-12-02 18:00 归还，目前已超期，请尽快归还。', '1', 'eqadmin', '2026-12-03 08:00:00', 'eqadmin', '2026-12-03 08:00:00', 'A01A03', 0),
  ('demo-notice-03', 'demo-apply-11', 'U_EQSTUDENT', '设备借用已超期', '您借用的【树莓派实验套件】应于 2026-12-03 18:00 归还，目前已超期，请尽快归还。', '0', 'eqadmin', '2026-12-04 08:05:00', 'eqadmin', '2026-12-04 08:05:00', 'A01A03', 0),
  ('demo-notice-04', NULL, NULL, '实验室设备盘点通知', '学院将于 12 月 15 日开展设备盘点，请各借用人在 12 月 12 日前归还仍在借设备。', '0', 'eqadmin', '2026-12-02 09:00:00', 'eqadmin', '2026-12-02 09:00:00', 'A01A03', 0),
  ('demo-notice-05', NULL, NULL, '3D 打印机暂停使用', '3D 打印机因喷头故障正在维修，维修期间暂停借出，恢复时间另行通知。', '0', 'eqadmin', '2026-12-04 10:10:00', 'eqadmin', '2026-12-04 10:10:00', 'A01A03', 0),
  ('demo-notice-06', 'demo-apply-03', 'U_EQSTUDENT', '借用申请审批通过', '您申请的【佳能扫描仪】已审批通过，请于 2026-12-07 09:00 到办公室 B101 领取。', '1', 'eqadmin', '2026-12-05 10:25:00', 'eqadmin', '2026-12-05 10:25:00', 'A01A03', 0);

-- ---------- 7. 库存对齐（可借=在库；维修/停用/报废为0） ----------
UPDATE eq_equipment e
SET e.available_num = CASE
    WHEN e.status = '1' THEN GREATEST(
        e.total_num - IFNULL((
            SELECT SUM(a.num) FROM eq_apply a
            WHERE a.equipment_id = e.id
              AND a.del_flag = 0
              AND a.status IN ('3','5')
        ), 0), 0)
    ELSE 0
END
WHERE e.id LIKE 'eq-%';

COMMIT;

-- 执行后可核对：
-- SELECT COUNT(*) FROM eq_category;   -- 6
-- SELECT COUNT(*) FROM eq_equipment;  -- 12
-- SELECT COUNT(*) FROM eq_apply;      -- 14（含原有已归还申请）
-- SELECT COUNT(*) FROM eq_record;     -- 8（含原有已归还流水）
-- SELECT COUNT(*) FROM eq_repair;     -- 4
-- SELECT COUNT(*) FROM eq_notice;     -- 6
