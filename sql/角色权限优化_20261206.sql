SET NAMES utf8mb4;
USE `jeecg-boot`;

-- 注意：本脚本执行于“角色精简”之前，目标是 42 个角色的收窄与补授。
-- 如果已经跑过 `角色精简_20261206.sql`，不要再单独重跑本脚本；最终状态以精简脚本为准。
-- ============================================================
-- 设备借用系统 角色权限优化脚本
-- 执行前备份：sql\backup_before_role_optimize_20261206.sql
-- 目标：
--   1. R01 降为“业务全景只读”，不再与 admin 重复
--   2. R02 系统管理员只保留系统管理，不再拥有任何设备业务权限
--   3. R03 安全管理员只保留用户与日志，不再看业务数据
--   4. R06 收回报废/盘点/调拨与分类维护，交给专岗
--   5. R25 改“特批”、R26 补“代录意见”、R34/R35/R37 维修三权分立
--   6. R39/R40 去掉与定位冲突的权限
--   7. 新建 eq_role_rule，把 3 天/7 天/30 天落到角色属性
-- ============================================================

-- ---------- 0. 先确认没有重复授权 ----------
DELETE rp1 FROM sys_role_permission rp1
JOIN sys_role_permission rp2
  ON rp1.role_id = rp2.role_id
 AND rp1.permission_id = rp2.permission_id
 AND rp1.id > rp2.id;

-- ---------- 1. R01 超级管理员 -> 演示观察员（全菜单只读） ----------
-- 删除全部按钮授权，只保留核心系统菜单 + 设备管理菜单
DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE rp.role_id = 'R01' AND p.menu_type = 2;

DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE rp.role_id = 'R01'
  AND p.menu_type IN (0,1)
  AND p.id NOT IN (
    '9502685863ab87f0ad1134142788a385', -- 首页
    'd7d6e2e4e2934f2c9385a623fd98c6f3', -- 系统管理
    '3f915b2769fc80648e92d04e84ca059d', -- 用户管理
    '190c2b43bec6a5f7a4194a85db67d96a', -- 角色管理
    '1170592628746878978',              -- 菜单管理
    '45c966826eeff4c99b8f8ebfe74511fc', -- 部门管理
    '1438782641187074050',              -- 数据字典
    '1439488251473993730',              -- 定时任务
    '1439533711676973057',              -- 日志管理
    'PM_EQ',
    '179636537605201','179636544951101','179636546113801',
    '179636542765401','179636541206101','179636543813701'
  );

UPDATE sys_role
SET role_name = '演示观察员',
    description = '【平台治理】设备业务与系统管理全景只读，用于答辩演示；无任何按钮权限；数据范围：全部只读'
WHERE id = 'R01';

-- ---------- 2. R02 系统管理员：只留系统管理 ----------
-- 2.1 删除全部设备业务权限（菜单 + 按钮）
DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE rp.role_id = 'R02'
  AND (
    p.perms LIKE 'eq%'
    OR p.perms LIKE 'equipment:%'
    OR p.id IN ('PM_EQ','179636537605201','179636544951101','179636546113801','179636542765401','179636541206101','179636543813701')
  );

-- 2.2 只保留 9 个系统管理菜单
DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE rp.role_id = 'R02'
  AND p.menu_type IN (0,1)
  AND p.id NOT IN (
    '9502685863ab87f0ad1134142788a385',
    'd7d6e2e4e2934f2c9385a623fd98c6f3',
    '3f915b2769fc80648e92d04e84ca059d',
    '190c2b43bec6a5f7a4194a85db67d96a',
    '1170592628746878978',
    '45c966826eeff4c99b8f8ebfe74511fc',
    '1438782641187074050',
    '1439488251473993730',
    '1439533711676973057'
  );

-- 2.3 删除已下架菜单下的孤儿按钮
DELETE rp FROM sys_role_permission rp
JOIN sys_permission p ON p.id = rp.permission_id
WHERE rp.role_id = 'R02'
  AND p.menu_type = 2
  AND (
    p.parent_id IS NULL
    OR p.parent_id NOT IN (
      '3f915b2769fc80648e92d04e84ca059d',
      '190c2b43bec6a5f7a4194a85db67d96a',
      '1170592628746878978',
      '45c966826eeff4c99b8f8ebfe74511fc',
      '1438782641187074050',
      '1439488251473993730',
      '1439533711676973057'
    )
  );

UPDATE sys_role
SET description = '【平台治理】账号、角色、菜单、部门、字典、定时任务与日志；无任何设备业务权限；数据范围：系统配置'
WHERE id = 'R02';

-- ---------- 3. R03 安全管理员：只留用户与日志 ----------
DELETE rp FROM sys_role_permission rp
WHERE rp.role_id = 'R03'
  AND rp.permission_id NOT IN (
    'd7d6e2e4e2934f2c9385a623fd98c6f3', -- 系统管理
    '3f915b2769fc80648e92d04e84ca059d', -- 用户管理
    '1439533711676973057'               -- 日志管理
  );

UPDATE sys_role
SET description = '【平台治理】账号安全核查与登录日志审计；只读用户与日志；无设备业务权限'
WHERE id = 'R03';

-- ---------- 4. R06 设备管理员：交回报废/盘点/调拨/分类维护 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R06'
  AND permission_id IN (
    'PB_EQ_SCRAP','PB_EQ_CHECK','PB_EQ_TRANSFER',
    'PB_CAT_ADD','PB_CAT_EDIT','PB_CAT_DEL','PB_CAT_DELB','PB_CAT_EXP','PB_CAT_IMP'
  );

UPDATE sys_role
SET description = '【资产】设备台账、借用申请与借还经办；分类维护、盘点、调拨、报废由专岗办理；数据范围：全校'
WHERE id = 'R06';

-- ---------- 5. R08 台账登记员：不再盘点 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R08' AND permission_id = 'PB_EQ_CHECK';

UPDATE sys_role
SET description = '【资产】新设备登记入库与信息补录，不删除、不盘点；数据范围：本部门'
WHERE id = 'R08';

-- ---------- 6. R27 保管员：损坏定责交回 R31 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R27' AND permission_id = 'PB_REC_DAMAGE';

UPDATE sys_role
SET description = '【借还经办】本实验室发放与归还验收；损坏定责由损坏定责员办理；数据范围：本实验室'
WHERE id = 'R27';

-- ---------- 7. R32 实验室负责人：明确为小型实验室合并岗 ----------
UPDATE sys_role
SET description = '【借还经办】本实验室全流程负责人；可合并发放与归还（小型实验室），大型实验室用 R28/R29 分离；数据范围：本实验室'
WHERE id = 'R32';

-- ---------- 8. 新增按钮：代录意见 / 特批 / 派单 / 验收 ----------
DELETE FROM sys_role_permission
WHERE permission_id IN ('PB_AP_REMARK','PB_AP_SPECIAL','PB_REP_DISPATCH','PB_REP_CHECK');
DELETE FROM sys_permission
WHERE id IN ('PB_AP_REMARK','PB_AP_SPECIAL','PB_REP_DISPATCH','PB_REP_CHECK');

INSERT INTO sys_permission (id,parent_id,name,url,component,is_route,menu_type,perms,perms_type,sort_no,is_leaf,keep_alive,hidden,status,del_flag)
VALUES ('PB_AP_REMARK','179636546113801','代录意见',NULL,NULL,0,2,'eqapply:eq_apply:remark','1',91,1,0,0,'1',0);

INSERT INTO sys_permission (id,parent_id,name,url,component,is_route,menu_type,perms,perms_type,sort_no,is_leaf,keep_alive,hidden,status,del_flag)
VALUES ('PB_AP_SPECIAL','179636546113801','特批',NULL,NULL,0,2,'eqapply:eq_apply:approveSpecial','1',92,1,0,0,'1',0);

INSERT INTO sys_permission (id,parent_id,name,url,component,is_route,menu_type,perms,perms_type,sort_no,is_leaf,keep_alive,hidden,status,del_flag)
VALUES ('PB_REP_DISPATCH','179636541206101','接单派单',NULL,NULL,0,2,'eqrepair:eq_repair:dispatch','1',91,1,0,0,'1',0);

INSERT INTO sys_permission (id,parent_id,name,url,component,is_route,menu_type,perms,perms_type,sort_no,is_leaf,keep_alive,hidden,status,del_flag)
VALUES ('PB_REP_CHECK','179636541206101','维修验收',NULL,NULL,0,2,'eqrepair:eq_repair:check','1',92,1,0,0,'1',0);

-- ---------- 9. R25 分管校领导：只做特批 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R25' AND permission_id = 'PB_AP_APPROVE2';

INSERT INTO sys_role_permission (id,role_id,permission_id,operate_date)
VALUES ('RPOPT_R25_SPECIAL','R25','PB_AP_SPECIAL',NOW());

UPDATE sys_role
SET description = '【审批】特批单价高、影响面大的设备借用；不处理常规二级审批；数据范围：全校'
WHERE id = 'R25';

-- ---------- 10. R26 审批秘书：可代录意见，不能通过/驳回 ----------
INSERT INTO sys_role_permission (id,role_id,permission_id,operate_date)
VALUES ('RPOPT_R26_REMARK','R26','PB_AP_REMARK',NOW());

UPDATE sys_role
SET description = '【审批】代录审批意见、整理审批台账，无审批通过/驳回权；数据范围：本部门'
WHERE id = 'R26';

-- ---------- 11. 维修三权分立 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R34' AND permission_id = 'PB_REP_HANDLE';
INSERT INTO sys_role_permission (id,role_id,permission_id,operate_date)
VALUES ('RPOPT_R34_DISPATCH','R34','PB_REP_DISPATCH',NOW());
UPDATE sys_role
SET description = '【维修】接单、派单、登记外修厂商；不填写完工结论；数据范围：全校'
WHERE id = 'R34';

DELETE FROM sys_role_permission
WHERE role_id = 'R35' AND permission_id = 'PB_REP_ADD';
UPDATE sys_role
SET description = '【维修】填写故障原因、维修费用并完成维修；不接单、不验收；数据范围：全校'
WHERE id = 'R35';

DELETE FROM sys_role_permission
WHERE role_id = 'R37' AND permission_id = 'PB_REP_HANDLE';
INSERT INTO sys_role_permission (id,role_id,permission_id,operate_date)
VALUES ('RPOPT_R37_CHECK','R37','PB_REP_CHECK',NOW());
UPDATE sys_role
SET description = '【维修】验收维修结果，确认设备恢复可用；不参与完工填报；数据范围：全校'
WHERE id = 'R37';

-- ---------- 12. R39 统计报表员：不再看设备分类 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R39' AND permission_id = '179636537605201';

UPDATE sys_role
SET description = '【通知报表】设备利用率、借用 Top10、维修费用统计与明细导出；统计报表页下一阶段接入；数据范围：全校只读'
WHERE id = 'R39';

-- ---------- 13. R40 数据分析员：只保留分类字典回导 ----------
DELETE FROM sys_role_permission
WHERE role_id = 'R40'
  AND permission_id IN ('PB_AP_IMP','PB_EQ_IMP','PB_REC_IMP','PB_REP_IMP','PB_NOT_IMP');

UPDATE sys_role
SET description = '【通知报表】明细导出与分类字典回导；不能修改业务单据；数据范围：全校只读'
WHERE id = 'R40';

-- ---------- 14. R41 供应商：标注为预留角色 ----------
UPDATE sys_role
SET description = '【外部协作】查看本厂设备台账与维修记录；供应商字段接入后按厂过滤，当前为预留角色；数据范围：仅本厂设备'
WHERE id = 'R41';

-- ---------- 15. 角色业务规则表（3 天/7 天/30 天落到属性） ----------
CREATE TABLE IF NOT EXISTS eq_role_rule (
  role_code varchar(64) NOT NULL COMMENT '角色编码',
  max_days int NOT NULL DEFAULT 365 COMMENT '单次借用最长天数',
  need_dept_approval tinyint NOT NULL DEFAULT 0 COMMENT '是否强制二级审批',
  need_guarantor tinyint NOT NULL DEFAULT 0 COMMENT '是否需要校内担保人',
  remark varchar(255) DEFAULT NULL COMMENT '说明',
  PRIMARY KEY (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备借用角色业务规则';

INSERT INTO eq_role_rule (role_code,max_days,need_dept_approval,need_guarantor,remark) VALUES
('eq_student',3,0,0,'本科生单次不超过 3 天'),
('eq_graduate',7,0,0,'研究生单次不超过 7 天'),
('eq_teacher_applicant',30,0,0,'教师个人借用不超过 30 天'),
('eq_researcher',30,1,0,'科研人员高价值设备强制二级审批'),
('eq_lab_teacher',7,0,0,'实验课集体借用不超过 7 天'),
('eq_external',3,1,1,'校外人员不超过 3 天，需担保，强制二级'),
('eq_guest',3,0,0,'临时人员不超过 3 天，不可续借'),
('eq_alumni',3,1,0,'校友不超过 3 天，强制院系二级审批')
ON DUPLICATE KEY UPDATE
  max_days = VALUES(max_days),
  need_dept_approval = VALUES(need_dept_approval),
  need_guarantor = VALUES(need_guarantor),
  remark = VALUES(remark);

-- ---------- 16. admin 补齐四个新业务按钮 ----------
-- admin 是平台超级管理员，新增按钮也要同步授予，否则答辩时无法用 admin 演示特批/代录/派单/验收
INSERT INTO sys_role_permission(id,role_id,permission_id)
SELECT CONCAT('RPADM_',p.id), r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.id IN ('PB_AP_REMARK','PB_AP_SPECIAL','PB_REP_DISPATCH','PB_REP_CHECK')
WHERE r.role_code = 'admin'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- ---------- 17. 清理孤儿授权（角色或权限已删除的残留） ----------
DELETE rp FROM sys_role_permission rp
LEFT JOIN sys_role r ON r.id = rp.role_id
LEFT JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.id IS NULL OR p.id IS NULL;

-- ---------- 18. 校验输出 ----------
SELECT r.id, r.role_name, r.role_code, COUNT(rp.permission_id) AS perms
FROM sys_role r
LEFT JOIN sys_role_permission rp ON rp.role_id = r.id
GROUP BY r.id, r.role_name, r.role_code
ORDER BY CAST(SUBSTR(r.id,2) AS UNSIGNED);
