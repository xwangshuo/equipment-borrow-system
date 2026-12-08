-- ============================================================
-- 实验室资源共建共享平台 扩展建表脚本
-- 在「设备借用与预约管理系统」基础上升级：
--   资源中心 = 设备 + 场地 + 耗材
--   业务办理 = 设备借用 + 场地预约 + 耗材领用
--   资产运维 = 维修 + 调拨 + 报废 + 盘点
-- 数据库：jeecg-boot，表前缀 eq_
-- 执行方式：mysql -uroot -p jeecg-boot < 本文件
-- ============================================================

USE `jeecg-boot`;

-- ------------------------------------------------------------
-- 1. 场地台账（实验室 / 机房 / 会议室 / 研讨室）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_room` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `room_code`      varchar(50)  NOT NULL COMMENT '场地编号',
  `room_name`      varchar(100) NOT NULL COMMENT '场地名称',
  `room_type`      varchar(2)   DEFAULT '1' COMMENT '类型(1实验室 2机房 3会议室 4研讨室)',
  `building`       varchar(50)  DEFAULT NULL COMMENT '所在楼栋',
  `floor_no`       varchar(20)  DEFAULT NULL COMMENT '楼层',
  `capacity`       int          DEFAULT 0 COMMENT '容纳人数',
  `open_start`     varchar(5)   DEFAULT '08:00' COMMENT '开放开始时间',
  `open_end`       varchar(5)   DEFAULT '22:00' COMMENT '开放结束时间',
  `status`         varchar(2)   DEFAULT '1' COMMENT '状态(1开放 2停用 3维护中)',
  `manager`        varchar(50)  DEFAULT NULL COMMENT '负责人',
  `manager_phone`  varchar(20)  DEFAULT NULL COMMENT '负责人电话',
  `facility_desc`  varchar(500) DEFAULT NULL COMMENT '配套设施说明',
  `image_url`      varchar(255) DEFAULT NULL COMMENT '场地图片',
  `remark`         varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记(0正常 1删除)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_code` (`room_code`),
  KEY `idx_room_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地台账';

-- ------------------------------------------------------------
-- 2. 场地预约（核心业务表，含时段冲突检测）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_booking` (
  `id`              varchar(36)  NOT NULL COMMENT '主键',
  `booking_no`      varchar(50)  DEFAULT NULL COMMENT '预约单号',
  `room_id`         varchar(36)  NOT NULL COMMENT '场地ID',
  `room_name`       varchar(100) DEFAULT NULL COMMENT '场地名称(冗余)',
  `applicant_id`    varchar(36)  DEFAULT NULL COMMENT '申请人ID',
  `applicant_name`  varchar(50)  DEFAULT NULL COMMENT '申请人姓名',
  `booking_date`    date         DEFAULT NULL COMMENT '预约日期',
  `start_time`      datetime     NOT NULL COMMENT '开始时间',
  `end_time`        datetime     NOT NULL COMMENT '结束时间',
  `num_people`      int          DEFAULT 1 COMMENT '使用人数',
  `purpose`         varchar(500) DEFAULT NULL COMMENT '用途说明',
  `status`          varchar(2)   DEFAULT '0' COMMENT '状态(0待审核 1已通过 2已驳回 3使用中 4已完成 5已取消 6已爽约)',
  `approver`        varchar(50)  DEFAULT NULL COMMENT '审核人',
  `approve_time`    datetime     DEFAULT NULL COMMENT '审核时间',
  `approve_remark`  varchar(1000) DEFAULT NULL COMMENT '审核意见',
  `checkin_time`    datetime     DEFAULT NULL COMMENT '签到时间',
  `actual_end_time` datetime     DEFAULT NULL COMMENT '实际结束时间',
  `create_by`       varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`     datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`       varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`     datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`    varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`        tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_booking_no` (`booking_no`),
  KEY `idx_booking_conflict` (`room_id`,`booking_date`,`status`,`start_time`,`end_time`),
  KEY `idx_booking_user` (`applicant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地预约申请';

-- ------------------------------------------------------------
-- 3. 耗材台账（低值易耗品，领用不归还）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_consumable` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `consumable_code` varchar(50) NOT NULL COMMENT '耗材编号',
  `consumable_name` varchar(100) NOT NULL COMMENT '耗材名称',
  `category`       varchar(50)  DEFAULT NULL COMMENT '耗材分类',
  `spec`           varchar(100) DEFAULT NULL COMMENT '规格',
  `unit`           varchar(20)  DEFAULT '个' COMMENT '计量单位',
  `total_num`      int          DEFAULT 0 COMMENT '库存总量',
  `available_num`  int          DEFAULT 0 COMMENT '可用数量',
  `warn_threshold` int          DEFAULT 5 COMMENT '库存预警阈值',
  `location`       varchar(100) DEFAULT NULL COMMENT '存放位置',
  `supplier`       varchar(100) DEFAULT NULL COMMENT '供应商',
  `price`          decimal(10,2) DEFAULT NULL COMMENT '参考单价',
  `status`         varchar(2)   DEFAULT '1' COMMENT '状态(1正常 2停用)',
  `remark`         varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_consumable_code` (`consumable_code`),
  KEY `idx_consumable_name` (`consumable_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材台账';

-- ------------------------------------------------------------
-- 4. 耗材领用记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_consume_record` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `record_no`      varchar(50)  DEFAULT NULL COMMENT '领用单号',
  `consumable_id`  varchar(36)  NOT NULL COMMENT '耗材ID',
  `consumable_name` varchar(100) DEFAULT NULL COMMENT '耗材名称(冗余)',
  `applicant_id`   varchar(36)  DEFAULT NULL COMMENT '领用人ID',
  `applicant_name` varchar(50)  DEFAULT NULL COMMENT '领用人姓名',
  `num`            int          DEFAULT 1 COMMENT '领用数量',
  `purpose`        varchar(500) DEFAULT NULL COMMENT '用途说明',
  `status`         varchar(2)   DEFAULT '0' COMMENT '状态(0待发放 1已发放 2已驳回 3已退回)',
  `issuer`         varchar(50)  DEFAULT NULL COMMENT '发放人',
  `issue_time`     datetime     DEFAULT NULL COMMENT '发放时间',
  `remark`         varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_record_no` (`record_no`),
  KEY `idx_consume_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材领用记录';

-- ------------------------------------------------------------
-- 5. 资产调拨单
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_transfer` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `transfer_no`    varchar(50)  DEFAULT NULL COMMENT '调拨单号',
  `equipment_id`   varchar(36)  NOT NULL COMMENT '设备ID',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称(冗余)',
  `num`            int          DEFAULT 1 COMMENT '调拨数量',
  `from_location`  varchar(100) DEFAULT NULL COMMENT '调出位置',
  `to_location`    varchar(100) NOT NULL COMMENT '调入位置',
  `from_dept`      varchar(100) DEFAULT NULL COMMENT '调出部门',
  `to_dept`        varchar(100) DEFAULT NULL COMMENT '调入部门',
  `reason`         varchar(500) DEFAULT NULL COMMENT '调拨原因',
  `status`         varchar(2)   DEFAULT '0' COMMENT '状态(0待审批 1已通过 2已驳回 3已完成)',
  `approver`       varchar(50)  DEFAULT NULL COMMENT '审批人',
  `approve_time`   datetime     DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `operator`       varchar(50)  DEFAULT NULL COMMENT '经办人',
  `finish_time`    datetime     DEFAULT NULL COMMENT '完成时间',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_no` (`transfer_no`),
  KEY `idx_transfer_equip` (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产调拨单';

-- ------------------------------------------------------------
-- 6. 资产报废单
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_disposal` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `disposal_no`    varchar(50)  DEFAULT NULL COMMENT '报废单号',
  `equipment_id`   varchar(36)  NOT NULL COMMENT '设备ID',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称(冗余)',
  `num`            int          DEFAULT 1 COMMENT '报废数量',
  `reason`         varchar(500) DEFAULT NULL COMMENT '报废原因',
  `residual_value` decimal(10,2) DEFAULT NULL COMMENT '残值',
  `handle_way`     varchar(2)   DEFAULT '1' COMMENT '处置方式(1回收 2转让 3捐赠 4留作教具)',
  `status`         varchar(2)   DEFAULT '0' COMMENT '状态(0待鉴定 1已批准 2已驳回 3已处置)',
  `appraiser`      varchar(50)  DEFAULT NULL COMMENT '鉴定人',
  `appraise_time`  datetime     DEFAULT NULL COMMENT '鉴定时间',
  `approver`       varchar(50)  DEFAULT NULL COMMENT '审批人',
  `approve_time`   datetime     DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `finish_time`    datetime     DEFAULT NULL COMMENT '处置完成时间',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_disposal_no` (`disposal_no`),
  KEY `idx_disposal_equip` (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产报废单';

-- ------------------------------------------------------------
-- 7. 盘点任务
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_stocktake` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `stocktake_no`   varchar(50)  DEFAULT NULL COMMENT '盘点单号',
  `stocktake_name` varchar(100) DEFAULT NULL COMMENT '盘点名称',
  `scope`          varchar(2)   DEFAULT '1' COMMENT '范围(1全部资产 2按分类 3按位置)',
  `scope_value`    varchar(100) DEFAULT NULL COMMENT '范围取值(分类名/位置)',
  `plan_date`      date         DEFAULT NULL COMMENT '计划盘点日期',
  `status`         varchar(2)   DEFAULT '0' COMMENT '状态(0进行中 1已完成)',
  `total_count`    int          DEFAULT 0 COMMENT '盘点条目数',
  `normal_count`   int          DEFAULT 0 COMMENT '正常数',
  `profit_count`   int          DEFAULT 0 COMMENT '盘盈数',
  `loss_count`     int          DEFAULT 0 COMMENT '盘亏数',
  `operator`       varchar(50)  DEFAULT NULL COMMENT '盘点人',
  `finish_time`    datetime     DEFAULT NULL COMMENT '完成时间',
  `remark`         varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_no` (`stocktake_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点任务';

-- ------------------------------------------------------------
-- 8. 盘点明细
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `eq_stocktake_item` (
  `id`             varchar(36)  NOT NULL COMMENT '主键',
  `stocktake_id`   varchar(36)  NOT NULL COMMENT '盘点任务ID',
  `equipment_id`   varchar(36)  DEFAULT NULL COMMENT '设备ID',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称',
  `location`       varchar(100) DEFAULT NULL COMMENT '存放位置',
  `book_num`       int          DEFAULT 0 COMMENT '账面数量',
  `actual_num`     int          DEFAULT NULL COMMENT '实盘数量',
  `diff_num`       int          DEFAULT 0 COMMENT '差异数量',
  `result`         varchar(2)   DEFAULT '0' COMMENT '结果(0未盘 1正常 2盘盈 3盘亏)',
  `remark`         varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by`      varchar(50)  DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`      varchar(50)  DEFAULT NULL COMMENT '更新人',
  `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
  `sys_org_code`   varchar(64)  DEFAULT NULL COMMENT '所属部门',
  `del_flag`       tinyint      DEFAULT 0 COMMENT '删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_item_stocktake` (`stocktake_id`),
  KEY `idx_item_equip` (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点明细';

-- ------------------------------------------------------------
-- 演示数据：场地 8 个
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_room`
(`id`,`room_code`,`room_name`,`room_type`,`building`,`floor_no`,`capacity`,`open_start`,`open_end`,`status`,`manager`,`manager_phone`,`facility_desc`,`create_time`,`del_flag`) VALUES
('room-001','CD-A301','计算机实验室 A301','1','实验楼','3','40','08:00','22:00','1','李建国','0315-8803001','40 台联想台式机、投影、空调',NOW(),0),
('room-002','CD-A302','网络工程实验室 A302','1','实验楼','3','30','08:00','21:00','1','王海燕','0315-8803002','华为交换机 10 台、机柜、综合布线台',NOW(),0),
('room-003','CD-B201','电子技术实验室 B201','1','实验楼','2','24','08:30','20:00','1','张伟','0315-8803003','示波器 12 台、信号发生器、万用表',NOW(),0),
('room-004','JF-101','中心机房 101','2','机房楼','1','15','00:00','23:59','1','刘强','0315-8803004','服务器机柜 6 组、精密空调、UPS',NOW(),0),
('room-005','HY-201','学术会议室 201','3','综合楼','2','50','08:00','18:00','1','陈静','0315-8803005','投影、音响、视频会议终端',NOW(),0),
('room-006','YT-305','研讨室 305','4','综合楼','3','12','08:00','22:00','1','赵敏','0315-8803006','白板、圆桌、无线投屏',NOW(),0),
('room-007','CD-B203','嵌入式实验室 B203','1','实验楼','2','20','09:00','21:00','2','孙磊','0315-8803007','嵌入式开发板 20 套（设备检修中）',NOW(),0),
('room-008','CD-A305','人工智能实验室 A305','1','实验楼','3','25','08:00','23:00','1','周涛','0315-8803008','GPU 工作站 8 台、数据集服务器',NOW(),0);

-- ------------------------------------------------------------
-- 演示数据：耗材 10 种
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_consumable`
(`id`,`consumable_code`,`consumable_name`,`category`,`spec`,`unit`,`total_num`,`available_num`,`warn_threshold`,`location`,`supplier`,`price`,`status`,`create_time`,`del_flag`) VALUES
('cons-001','HC-0001','网线（超五类）','网络耗材','1m 成品跳线','根',200,168,30,'实验楼 A301 储物柜','唐山华信数码',3.50,'1',NOW(),0),
('cons-002','HC-0002','RJ45 水晶头','网络耗材','Cat5e 屏蔽','个',500,420,100,'实验楼 A301 储物柜','唐山华信数码',0.80,'1',NOW(),0),
('cons-003','HC-0003','焊锡丝','电子耗材','0.8mm 500g','卷',40,12,10,'实验楼 B201 工具柜','深圳亿铖电子',45.00,'1',NOW(),0),
('cons-004','HC-0004','万用表电池','电子耗材','9V 碱性','节',80,26,20,'实验楼 B201 工具柜','深圳亿铖电子',12.00,'1',NOW(),0),
('cons-005','HC-0005','A4 打印纸','办公耗材','70g 500 张/包','包',120,64,20,'综合楼 201 库房','唐山纸业',22.00,'1',NOW(),0),
('cons-006','HC-0006','实验记录本','办公耗材','A5 100 页','本',60,9,15,'综合楼 201 库房','唐山纸业',8.00,'1',NOW(),0),
('cons-007','HC-0007','防静电手套','防护耗材','均码','副',100,45,20,'实验楼 B201 工具柜','河北安防用品',6.50,'1',NOW(),0),
('cons-008','HC-0008','导热硅脂','电子耗材','2g 装','支',30,13,10,'机房 101 备件柜','深圳亿铖电子',15.00,'1',NOW(),0),
('cons-009','HC-0009','标签色带','办公耗材','12mm 白底黑字','卷',25,4,8,'综合楼 201 库房','唐山华信数码',35.00,'1',NOW(),0),
('cons-010','HC-0010','SD 存储卡','数码耗材','32G Class10','张',20,6,5,'人工智能实验室 A305','唐山华信数码',58.00,'2',NOW(),0);

-- ------------------------------------------------------------
-- 演示数据：场地预约 10 条（覆盖 6 种状态）
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_booking`
(`id`,`booking_no`,`room_id`,`room_name`,`applicant_id`,`applicant_name`,`booking_date`,`start_time`,`end_time`,`num_people`,`purpose`,`status`,`approver`,`approve_time`,`approve_remark`,`create_by`,`create_time`,`del_flag`) VALUES
('bk-demo-01','YY20261208001','room-001','计算机实验室 A301','demo-student','王硕',DATE_ADD(CURDATE(),INTERVAL 1 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 1 DAY),INTERVAL 19 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 1 DAY),INTERVAL 21 HOUR),8,'数据结构课程实验','0',NULL,NULL,NULL,'demo-student',NOW(),0),
('bk-demo-02','YY20261208002','room-002','网络工程实验室 A302','demo-teacher','刘老师',DATE_ADD(CURDATE(),INTERVAL 2 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 2 DAY),INTERVAL 14 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 2 DAY),INTERVAL 16 HOUR),20,'计算机网络实训','1','demo-leader',NOW(),'同意，注意设备交接','demo-teacher',NOW(),0),
('bk-demo-03','YY20261208003','room-005','学术会议室 201','demo-teacher','刘老师',DATE_ADD(CURDATE(),INTERVAL 3 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 3 DAY),INTERVAL 9 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 3 DAY),INTERVAL 11 HOUR),30,'课程答辩评审','1','demo-leader',NOW(),'同意','demo-teacher',NOW(),0),
('bk-demo-04','YY20261208004','room-008','人工智能实验室 A305','demo-graduate','李研究生',DATE_ADD(CURDATE(),INTERVAL -1 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL -1 DAY),INTERVAL 9 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL -1 DAY),INTERVAL 12 HOUR),6,'模型训练','4','demo-leader',NOW(),'同意','demo-graduate',NOW(),0),
('bk-demo-05','YY20261208005','room-003','电子技术实验室 B201','demo-student','王硕',DATE_ADD(CURDATE(),INTERVAL -2 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL -2 DAY),INTERVAL 15 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL -2 DAY),INTERVAL 17 HOUR),4,'电路实验','6','demo-leader',NOW(),'同意','demo-student',NOW(),0),
('bk-demo-06','YY20261208006','room-001','计算机实验室 A301','demo-student2','张晓',DATE_ADD(CURDATE(),INTERVAL 1 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 1 DAY),INTERVAL 9 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 1 DAY),INTERVAL 11 HOUR),10,'算法竞赛训练','1','demo-leader',NOW(),'同意','demo-student2',NOW(),0),
('bk-demo-07','YY20261208007','room-006','研讨室 305','demo-graduate','李研究生',DATE_ADD(CURDATE(),INTERVAL 1 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 1 DAY),INTERVAL 20 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 1 DAY),INTERVAL 22 HOUR),5,'课题讨论','0',NULL,NULL,NULL,'demo-graduate',NOW(),0),
('bk-demo-08','YY20261208008','room-004','中心机房 101','demo-keeper','张保管',CURDATE(),DATE_ADD(CURDATE(),INTERVAL 8 HOUR),DATE_ADD(CURDATE(),INTERVAL 10 HOUR),3,'服务器巡检','3','demo-leader',NOW(),'同意','demo-keeper',NOW(),0),
('bk-demo-09','YY20261208009','room-005','学术会议室 201','demo-teacher2','陈老师',DATE_ADD(CURDATE(),INTERVAL 4 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 4 DAY),INTERVAL 14 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 4 DAY),INTERVAL 15 HOUR),15,'教研室会议','2','demo-leader',NOW(),'与校级会议冲突','demo-teacher2',NOW(),0),
('bk-demo-10','YY20261208010','room-002','网络工程实验室 A302','demo-student3','赵磊',DATE_ADD(CURDATE(),INTERVAL 5 DAY),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 5 DAY),INTERVAL 19 HOUR),DATE_ADD(DATE_ADD(CURDATE(),INTERVAL 5 DAY),INTERVAL 21 HOUR),12,'组网实验','5',NULL,NULL,NULL,'demo-student3',NOW(),0);

-- ------------------------------------------------------------
-- 演示数据：耗材领用 8 条
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_consume_record`
(`id`,`record_no`,`consumable_id`,`consumable_name`,`applicant_id`,`applicant_name`,`num`,`purpose`,`status`,`issuer`,`issue_time`,`create_by`,`create_time`,`del_flag`) VALUES
('cr-demo-01','LY20261208001','cons-001','网线（超五类）','demo-student','王硕',10,'综合布线实验','1','demo-keeper',NOW(),'demo-student',NOW(),0),
('cr-demo-02','LY20261208002','cons-002','RJ45 水晶头','demo-student','王硕',20,'综合布线实验','1','demo-keeper',NOW(),'demo-student',NOW(),0),
('cr-demo-03','LY20261208003','cons-003','焊锡丝','demo-teacher','刘老师',2,'电子工艺实训','1','demo-keeper',NOW(),'demo-teacher',NOW(),0),
('cr-demo-04','LY20261208004','cons-005','A4 打印纸','demo-teacher','刘老师',5,'课程材料打印','1','demo-keeper',NOW(),'demo-teacher',NOW(),0),
('cr-demo-05','LY20261208005','cons-006','实验记录本','demo-graduate','李研究生',10,'课题实验记录','0',NULL,NULL,'demo-graduate',NOW(),0),
('cr-demo-06','LY20261208006','cons-009','标签色带','demo-keeper','张保管',3,'设备标签打印','1','demo-keeper',NOW(),'demo-keeper',NOW(),0),
('cr-demo-07','LY20261208007','cons-004','万用表电池','demo-student2','张晓',8,'电路实验','1','demo-keeper',NOW(),'demo-student2',NOW(),0),
('cr-demo-08','LY20261208008','cons-010','SD 存储卡','demo-student3','赵磊',5,'数据采集实验','2','demo-keeper',NOW(),'demo-student3',NOW(),0);

-- ------------------------------------------------------------
-- 演示数据：调拨 4 条
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_transfer`
(`id`,`transfer_no`,`equipment_id`,`equipment_name`,`num`,`from_location`,`to_location`,`from_dept`,`to_dept`,`reason`,`status`,`approver`,`approve_time`,`operator`,`finish_time`,`create_by`,`create_time`,`del_flag`) VALUES
('tf-demo-01','DB20261208001','eq-001','联想台式机',2,'实验楼 A301','多媒体教室 A305','信息学院','信息学院','A305 新建人工智能实验室补充算力','3','demo-asset',NOW(),'demo-keeper',NOW(),'demo-keeper',NOW(),0),
('tf-demo-02','DB20261208002','eq-002','数字示波器',1,'实验楼 B202','实验楼 B201','电子学院','电子学院','B201 课程实验用','1','demo-asset',NOW(),'demo-keeper',NULL,'demo-keeper',NOW(),0),
('tf-demo-03','DB20261208003','eq-003','华为交换机',1,'网络机房 101','网络工程实验室 A302','信息学院','信息学院','组网实训室建设','0',NULL,NULL,NULL,NULL,'demo-keeper',NOW(),0),
('tf-demo-04','DB20261208004','eq-004','爱普生投影仪',1,'多媒体教室 A305','学术会议室 201','校办','校办','会议室设备更新','2','demo-asset',NOW(),NULL,NULL,'demo-keeper',NOW(),0);

-- ------------------------------------------------------------
-- 演示数据：报废 4 条
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_disposal`
(`id`,`disposal_no`,`equipment_id`,`equipment_name`,`num`,`reason`,`residual_value`,`handle_way`,`status`,`appraiser`,`appraise_time`,`approver`,`approve_time`,`create_by`,`create_time`,`del_flag`) VALUES
('dp-demo-01','BF20261208001','eq-005','惠普激光打印机',1,'使用年限超过 10 年，定影组件损坏，维修成本高于残值',50.00,'1','3','demo-tech',NOW(),'demo-asset',NOW(),'demo-keeper',NOW(),0),
('dp-demo-02','BF20261208002','eq-006','数字万用表',2,'表笔接口烧毁，无法校准',20.00,'1','1','demo-tech',NOW(),'demo-asset',NOW(),'demo-keeper',NOW(),0),
('dp-demo-03','BF20261208003','eq-009','3D 打印机',1,'热床与挤出机损坏，配件已停产',100.00,'2','0',NULL,NULL,NULL,NULL,'demo-keeper',NOW(),0),
('dp-demo-04','BF20261208004','eq-011','戴尔服务器',1,'性能无法满足现有业务，已过维保期',800.00,'4','1','demo-tech',NOW(),'demo-asset',NOW(),'demo-keeper',NOW(),0);

-- ------------------------------------------------------------
-- 演示数据：盘点任务 2 个 + 明细
-- ------------------------------------------------------------
INSERT IGNORE INTO `eq_stocktake`
(`id`,`stocktake_no`,`stocktake_name`,`scope`,`scope_value`,`plan_date`,`status`,`total_count`,`normal_count`,`profit_count`,`loss_count`,`operator`,`finish_time`,`create_by`,`create_time`,`del_flag`) VALUES
('st-demo-01','PD20261130001','2026 年秋季学期全院资产盘点','1',NULL,DATE_SUB(CURDATE(),INTERVAL 7 DAY),'1',12,10,1,1,'demo-keeper',NOW(),'demo-keeper',NOW(),0),
('st-demo-02','PD20261208002','创客实验室 A306 专项盘点','3','创客实验室 A306',DATE_ADD(CURDATE(),INTERVAL 3 DAY),'0',5,0,0,0,'demo-keeper',NULL,'demo-keeper',NOW(),0);

INSERT IGNORE INTO `eq_stocktake_item`
(`id`,`stocktake_id`,`equipment_id`,`equipment_name`,`location`,`book_num`,`actual_num`,`diff_num`,`result`,`create_time`,`del_flag`) VALUES
('sti-demo-01','st-demo-01','eq-001','联想台式机','实验楼 A301',10,10,0,'1',NOW(),0),
('sti-demo-02','st-demo-01','eq-002','数字示波器','实验楼 B202',5,5,0,'1',NOW(),0),
('sti-demo-03','st-demo-01','eq-003','华为交换机','网络机房 101',3,2,-1,'3',NOW(),0),
('sti-demo-04','st-demo-01','eq-004','爱普生投影仪','多媒体教室 A305',2,2,0,'1',NOW(),0),
('sti-demo-05','st-demo-01','eq-005','惠普激光打印机','办公室 B101',4,4,0,'1',NOW(),0),
('sti-demo-06','st-demo-01','eq-006','数字万用表','实验楼 B203',8,8,0,'1',NOW(),0),
('sti-demo-07','st-demo-01','eq-008','无线 AP','实训楼走廊',6,7,1,'2',NOW(),0),
('sti-demo-08','st-demo-02','eq-007','树莓派实验套件','创客实验室 A306',12,NULL,0,'0',NOW(),0),
('sti-demo-09','st-demo-02','eq-009','3D 打印机','创客实验室 A306',2,NULL,0,'0',NOW(),0),
('sti-demo-10','st-demo-02','eq-012','希沃电子白板','多媒体教室 A308',2,NULL,0,'0',NOW(),0);

-- 完成。菜单与按钮权限见「实验室资源平台菜单与权限.sql」。
