-- ============================================================
-- 设备借用与预约管理系统 建表脚本
-- 数据库：jeecg-boot（已初始化）
-- 表前缀 eq_，避免与系统表 sys_ 混淆
-- 执行方式：Navicat 连接本机 MySQL → 打开 jeecg-boot 库 → 运行本文件
-- ============================================================

USE `jeecg-boot`;

-- ------------------------------------------------------------
-- 1. 设备分类
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_category` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `category_name`  varchar(100) NOT NULL COMMENT '分类名称',
  `category_code`  varchar(50)  DEFAULT NULL COMMENT '分类编码',
  `sort_no`        int          DEFAULT 0 COMMENT '排序号',
  `remark`         varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记(0正常 1删除)',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备分类';

-- ------------------------------------------------------------
-- 2. 设备台账
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_equipment` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `equipment_code` varchar(50)  NOT NULL COMMENT '设备编号',
  `equipment_name` varchar(100) NOT NULL COMMENT '设备名称',
  `category_id`    varchar(36)  DEFAULT NULL COMMENT '所属分类',
  `model`          varchar(100) DEFAULT NULL COMMENT '型号',
  `spec`           varchar(100) DEFAULT NULL COMMENT '规格',
  `location`       varchar(100) DEFAULT NULL COMMENT '存放位置',
  `total_num`      int          DEFAULT 1 COMMENT '总数量',
  `available_num`  int          DEFAULT 1 COMMENT '可借数量',
  `status`         varchar(10)  DEFAULT '1' COMMENT '状态(1正常 2维修中 3停用 4报废)',
  `purchase_date`  date         DEFAULT NULL COMMENT '购置日期',
  `keeper`         varchar(50)  DEFAULT NULL COMMENT '保管人',
  `image_url`      varchar(255) DEFAULT NULL COMMENT '设备图片',
  `remark`         varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_eq_category` (`category_id`),
  KEY `idx_eq_status`   (`status`),
  CONSTRAINT `chk_eq_stock` CHECK (`available_num` >= 0 AND `available_num` <= `total_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备台账';

-- ------------------------------------------------------------
-- 3. 借用申请（核心业务表）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_apply` (
  `id`              varchar(36)  NOT NULL COMMENT '主键',
  `apply_no`        varchar(50)  DEFAULT NULL COMMENT '申请单号',
  `applicant_id`    varchar(36)  DEFAULT NULL COMMENT '申请人ID',
  `applicant_name`  varchar(50)  DEFAULT NULL COMMENT '申请人姓名',
  `equipment_id`    varchar(36)  NOT NULL COMMENT '设备ID',
  `equipment_name`  varchar(100) DEFAULT NULL COMMENT '设备名称(冗余)',
  `num`             int          DEFAULT 1 COMMENT '借用数量',
  `start_time`      datetime     NOT NULL COMMENT '借用开始时间',
  `end_time`        datetime     NOT NULL COMMENT '借用结束时间',
  `purpose`         varchar(500) DEFAULT NULL COMMENT '用途说明',
  `status`          varchar(10)  DEFAULT '0' COMMENT '状态(0待审批 1已通过 2已驳回 3已借出 4已归还 5已超期 6待二级审批 7已取消)',
  `approver`        varchar(50)  DEFAULT NULL COMMENT '末次审批人',
  `approve_time`    datetime     DEFAULT NULL COMMENT '末次审批时间',
  `approve_remark`  varchar(1000) DEFAULT NULL COMMENT '审批意见',
  `first_approver`  varchar(50)  DEFAULT NULL COMMENT '一级审批人姓名',
  `first_approver_id` varchar(36) DEFAULT NULL COMMENT '一级审批人ID',
  `first_approve_time` datetime DEFAULT NULL COMMENT '一级审批时间',
  `create_by`       varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`     datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`       varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`     datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`    varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`        tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_apply_no` (`apply_no`),
  KEY `idx_apply_conflict` (`equipment_id`,`status`,`start_time`,`end_time`),
  KEY `idx_apply_status`    (`status`),
  KEY `idx_apply_user`      (`applicant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备借用申请';

-- ------------------------------------------------------------
-- 4. 借还记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_record` (
  `id`           varchar(36)  NOT NULL COMMENT '主键',
  `apply_id`     varchar(36)  DEFAULT NULL COMMENT '申请ID',
  `equipment_id` varchar(36)  DEFAULT NULL COMMENT '设备ID',
  `borrow_time`  datetime     DEFAULT NULL COMMENT '实际借出时间',
  `return_time`  datetime     DEFAULT NULL COMMENT '实际归还时间',
  `is_overdue`   varchar(2)   DEFAULT '0' COMMENT '是否超期(0否 1是)',
  `damage_desc`  varchar(255) DEFAULT NULL COMMENT '损坏说明',
  `operator`     varchar(50)  DEFAULT NULL COMMENT '经办人',
  `create_by`    varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`  datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`    varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`  datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code` varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`     tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_rec_apply` (`apply_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备借还记录';

-- ------------------------------------------------------------
-- 5. 维修记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_repair` (
  `id`           varchar(36)  NOT NULL COMMENT '主键',
  `equipment_id` varchar(36)  DEFAULT NULL COMMENT '设备ID',
  `repair_date`  date         DEFAULT NULL COMMENT '维修日期',
  `fault_desc`   varchar(500) DEFAULT NULL COMMENT '故障描述',
  `cost`         decimal(10,2) DEFAULT NULL COMMENT '维修费用',
  `status`       varchar(2)   DEFAULT '0' COMMENT '状态(0待维修 1已完工待验收 2已验收)',
  `handler`      varchar(50)  DEFAULT NULL COMMENT '维修人',
  `finish_time`  datetime     DEFAULT NULL COMMENT '完成时间',
  `create_by`    varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`  datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`    varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`  datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code` varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`     tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_repair_equip` (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备维修记录';

-- ------------------------------------------------------------
-- 6. 超期通知
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_notice` (
  `id`          varchar(36)  NOT NULL COMMENT '主键',
  `apply_id`    varchar(36)  DEFAULT NULL COMMENT '申请ID',
  `user_id`     varchar(36)  DEFAULT NULL COMMENT '接收人ID',
  `title`       varchar(100) DEFAULT NULL COMMENT '标题',
  `content`     varchar(500) DEFAULT NULL COMMENT '内容',
  `is_read`     varchar(2)   DEFAULT '0' COMMENT '是否已读(0否 1是)',
  `create_by`   varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time` datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`   varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time` datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code` varchar(64) DEFAULT NULL COMMENT '所属部门',
  `del_flag`    tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_notice_user` (`user_id`),
  KEY `idx_notice_apply` (`apply_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='超期通知';

-- ------------------------------------------------------------
-- 初始化数据（分类 + 几台示例设备，方便演示）
-- ------------------------------------------------------------
INSERT INTO `eq_category` (`id`,`category_name`,`category_code`,`sort_no`,`create_time`,`del_flag`) VALUES
('cate-001','计算机类','COMP',1,NOW(),0),
('cate-002','电子仪器','ELEC',2,NOW(),0),
('cate-003','网络设备','NET',3,NOW(),0);

INSERT INTO `eq_equipment` (`id`,`equipment_code`,`equipment_name`,`category_id`,`model`,`location`,`total_num`,`available_num`,`status`,`create_time`,`del_flag`) VALUES
('eq-001','SB-0001','联想台式机','cate-001','ThinkCentre M720','实验楼 A301',10,10,'1',NOW(),0),
('eq-002','SB-0002','示波器','cate-002','Tektronix TBS1102','实验楼 B202',5,5,'1',NOW(),0),
('eq-003','SB-0003','华为交换机','cate-003','S5735','机房 101',3,3,'1',NOW(),0);

-- 完成。之后到「低代码开发 → Online表单开发 → 代码生成」里选这 6 张表生成代码。
