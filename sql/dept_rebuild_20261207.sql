-- =============================================================
-- 组织机构重建：把 Jeecg 默认演示组织换成学院/实验室结构
-- 执行时间：2026-12-07
-- 说明：
--   1) 原 sys_depart 是 Jeecg 自带演示数据（北京国炬软件、北京卓尔互动、控股集团…），
--      与本系统（高校实验室设备借用）无关，答辩时会被问“你们学院在哪”。
--   2) 本脚本整体替换为“华北理工大学 → 管理学院 → 信息管理系 / 实验教学中心 → 四个实验室”，
--      外加设备与实验室管理处、教务处、校领导三个校级节点。
--   3) 同时清理部门权限/部门角色等演示残留（原数据引用的部门已不存在）。
--   4) 编码必须是 3 位一段的层级码（如 H01A01A02），否则登录时解析部门全名会抛
--      “编码长度必须能被固定位数整除”（SysDepartServiceImpl.getCodeHierarchy）。
-- =============================================================

DELETE FROM sys_depart_permission;
DELETE FROM sys_depart_role_permission;
DELETE FROM sys_depart_role;
DELETE FROM sys_user_depart;
DELETE FROM sys_depart;

INSERT INTO sys_depart (id, parent_id, depart_name, org_category, org_code, depart_order, status, del_flag, iz_leaf, memo, create_time)
VALUES
('d_hb',   '',        '华北理工大学',         '1', 'H01',         1, '1', '0', 0, '校级根节点', NOW()),
('d_gl',   'd_hb',    '管理学院',             '2', 'H01A01',      1, '1', '0', 0, '信息管理与信息系统专业所在学院', NOW()),
('d_xxgl', 'd_gl',    '信息管理系',           '2', 'H01A01A01',   1, '1', '0', 1, '承担信息管理与信息系统专业教学', NOW()),
('d_syjx', 'd_gl',    '实验教学中心',         '2', 'H01A01A02',   2, '1', '0', 0, '负责全院实验教学与设备管理', NOW()),
('d_jsj',  'd_syjx',  '计算机实验室',         '2', 'H01A01A02A01',1, '1', '0', 1, '机房、台式机、树莓派等', NOW()),
('d_wl',   'd_syjx',  '网络与信息安全实验室', '2', 'H01A01A02A02',2, '1', '0', 1, '交换机、无线 AP、服务器等', NOW()),
('d_dz',   'd_syjx',  '电子技术实验室',       '2', 'H01A01A02A03',3, '1', '0', 1, '示波器、万用表等电子仪器', NOW()),
('d_zc',   'd_syjx',  '智能制造实验室',       '2', 'H01A01A02A04',4, '1', '0', 1, '3D 打印、创客套件等', NOW()),
('d_sbc',  'd_hb',    '设备与实验室管理处',   '2', 'H01A02',      2, '1', '0', 1, '设备台账、借用审批、维修调度归口部门', NOW()),
('d_jw',   'd_hb',    '教务处',               '2', 'H01A03',      3, '1', '0', 1, '教学任务与借用规则审核', NOW()),
('d_xld',  'd_hb',    '校领导',               '2', 'H01A04',      4, '1', '0', 1, '分管校领导', NOW());

-- 存量账号按岗位归口
UPDATE sys_user SET org_code = 'H01A02' WHERE username IN ('admin', 'eqsys', 'eqadmin', 'eqaudit', 'eqdispatch', 'eqstat', 'eqguest');
UPDATE sys_user SET org_code = 'H01A01A02A01' WHERE username IN ('eqstudent', 'eqkeeper');
UPDATE sys_user SET org_code = 'H01A01A02' WHERE username IN ('eqlab', 'eqtech');
UPDATE sys_user SET org_code = 'H01A01' WHERE username = 'eqleader';
UPDATE sys_user SET org_code = 'H01A01A01' WHERE username = 'eqteacher';

-- 存量账号的所属部门关联
INSERT INTO sys_user_depart (ID, user_id, dep_id)
SELECT CONCAT('ud_', username), id,
       CASE
         WHEN username IN ('admin', 'eqsys', 'eqadmin', 'eqaudit', 'eqdispatch', 'eqstat', 'eqguest') THEN 'd_sbc'
         WHEN username IN ('eqstudent', 'eqkeeper') THEN 'd_jsj'
         WHEN username IN ('eqlab', 'eqtech') THEN 'd_syjx'
         WHEN username = 'eqleader' THEN 'd_gl'
         WHEN username = 'eqteacher' THEN 'd_xxgl'
       END
  FROM sys_user
 WHERE username IN ('admin', 'eqsys', 'eqadmin', 'eqaudit', 'eqdispatch', 'eqstat', 'eqguest',
                    'eqstudent', 'eqkeeper', 'eqlab', 'eqtech', 'eqleader', 'eqteacher');
