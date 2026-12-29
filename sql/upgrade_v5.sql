-- 在已有数据库上执行一次（幂等）：补 v5 表与字段
-- ============================================================
-- 湖畔林语后勤管理平台 · v5 结构增量
-- 覆盖：设备设施（水/电/电梯/消防）· 巡检 · 维保 · 保安 · 绿化 · 业主档案 · 车辆出入 · 工作人员档案
-- 说明：本文件幂等，可在已有库上重复执行（列存在则跳过，表不存在才创建）。
-- 全新安装：直接执行 schema.sql（已含本段）。
-- ============================================================

DROP PROCEDURE IF EXISTS hl_add_column;
DELIMITER $$
CREATE PROCEDURE hl_add_column(IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl TEXT)
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col) THEN
    SET @hl_sql = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN ', ddl);
    PREPARE hl_stmt FROM @hl_sql;
    EXECUTE hl_stmt;
    DEALLOCATE PREPARE hl_stmt;
  END IF;
END$$
DELIMITER ;

-- ---------- 既有表扩展：人员/业主档案 + 工单验收/返修 ----------
CALL hl_add_column('worker', 'staff_no', "`staff_no` VARCHAR(20) NOT NULL DEFAULT '' COMMENT '工号'");
CALL hl_add_column('worker', 'hire_date', "`hire_date` DATE DEFAULT NULL COMMENT '入职日期'");
CALL hl_add_column('worker', 'id_last4', "`id_last4` VARCHAR(4) NOT NULL DEFAULT '' COMMENT '证件号后四位（脱敏）'");
CALL hl_add_column('worker', 'emergency_contact', "`emergency_contact` VARCHAR(80) NOT NULL DEFAULT '' COMMENT '紧急联系人'");
CALL hl_add_column('worker', 'status', "`status` TINYINT NOT NULL DEFAULT 1 COMMENT '1在岗 0休假'");

CALL hl_add_column('owner', 'area', "`area` DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '建筑面积（㎡）'");
CALL hl_add_column('owner', 'house_type', "`house_type` VARCHAR(30) NOT NULL DEFAULT '' COMMENT '户型'");
CALL hl_add_column('owner', 'id_card', "`id_card` VARCHAR(30) NOT NULL DEFAULT '' COMMENT '证件号（脱敏展示）'");
CALL hl_add_column('owner', 'move_in_date', "`move_in_date` DATE DEFAULT NULL COMMENT '入住日期'");
CALL hl_add_column('owner', 'status', "`status` TINYINT NOT NULL DEFAULT 1 COMMENT '1在住 0迁出'");
CALL hl_add_column('owner', 'emergency_contact', "`emergency_contact` VARCHAR(80) NOT NULL DEFAULT '' COMMENT '紧急联系人'");

CALL hl_add_column('repair_order', 'owner_accepted', "`owner_accepted` TINYINT NOT NULL DEFAULT 0 COMMENT '业主验收：0未验收 1已验收 2申请返修'");
CALL hl_add_column('repair_order', 'accepted_time', "`accepted_time` DATETIME DEFAULT NULL COMMENT '验收时间'");
CALL hl_add_column('repair_order', 'accept_note', "`accept_note` VARCHAR(200) NOT NULL DEFAULT '' COMMENT '验收说明'");
CALL hl_add_column('repair_order', 'parent_order_id', "`parent_order_id` INT DEFAULT NULL COMMENT '返修关联的原工单ID'");

DROP PROCEDURE IF EXISTS hl_add_column;

-- ---------- 非维修类工作人员档案（保安/绿化/设备管理员） ----------
CREATE TABLE IF NOT EXISTS staff (
  id                INT PRIMARY KEY AUTO_INCREMENT,
  user_id           INT NOT NULL COMMENT '账号ID',
  staff_no          VARCHAR(20) NOT NULL DEFAULT '' COMMENT '工号',
  name              VARCHAR(50) NOT NULL COMMENT '姓名',
  post              VARCHAR(20) NOT NULL COMMENT '岗位：security保安/greening绿化/equipment设备',
  job_title         VARCHAR(50) DEFAULT '' COMMENT '职务',
  phone             VARCHAR(20) DEFAULT '' COMMENT '联系电话',
  hire_date         DATE DEFAULT NULL COMMENT '入职日期',
  id_last4          VARCHAR(4) DEFAULT '' COMMENT '证件号后四位（脱敏）',
  emergency_contact VARCHAR(80) DEFAULT '' COMMENT '紧急联系人',
  status            TINYINT NOT NULL DEFAULT 1 COMMENT '1在岗 0休假',
  community_id      INT NOT NULL DEFAULT 1,
  KEY idx_staff_user (user_id),
  KEY idx_staff_post (post)
) ENGINE=InnoDB COMMENT='非维修类工作人员档案';

-- ---------- 工作人员证书（维修/保安/绿化/设备共用） ----------
CREATE TABLE IF NOT EXISTS staff_certificate (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  staff_type    VARCHAR(20) NOT NULL COMMENT 'worker/security/greening/equipment',
  staff_id      INT NOT NULL,
  staff_name    VARCHAR(50) NOT NULL DEFAULT '',
  cert_name     VARCHAR(80) NOT NULL COMMENT '证书名称',
  cert_no       VARCHAR(60) DEFAULT '' COMMENT '证书编号',
  issuer        VARCHAR(80) DEFAULT '' COMMENT '发证机构',
  issue_date    DATE DEFAULT NULL COMMENT '发证日期',
  expire_date   DATE DEFAULT NULL COMMENT '有效期至',
  attachment    VARCHAR(300) DEFAULT '' COMMENT '证书附件',
  status        TINYINT NOT NULL DEFAULT 1 COMMENT '1有效 0失效',
  community_id  INT NOT NULL DEFAULT 1,
  KEY idx_cert_staff (staff_type, staff_id),
  KEY idx_cert_expire (expire_date)
) ENGINE=InnoDB COMMENT='工作人员证书';

-- ---------- 设备台账（水/电/电梯/消防/其他） ----------
CREATE TABLE IF NOT EXISTS equipment (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  code          VARCHAR(30) NOT NULL COMMENT '设备编号',
  name          VARCHAR(80) NOT NULL COMMENT '设备名称',
  category      VARCHAR(20) NOT NULL COMMENT 'WATER水/ELECTRIC电/ELEVATOR电梯/FIRE消防/OTHER其他',
  location      VARCHAR(120) DEFAULT '' COMMENT '安装位置',
  brand         VARCHAR(60) DEFAULT '' COMMENT '品牌',
  model         VARCHAR(60) DEFAULT '' COMMENT '型号',
  start_date    DATE DEFAULT NULL COMMENT '启用日期',
  status        TINYINT NOT NULL DEFAULT 0 COMMENT '0正常 1维修中 2停用',
  owner_id      INT DEFAULT NULL COMMENT '责任维修人员ID',
  owner_name    VARCHAR(50) DEFAULT '' COMMENT '责任人',
  inspect_cycle INT NOT NULL DEFAULT 30 COMMENT '巡检周期（天）',
  remark        VARCHAR(200) DEFAULT '',
  community_id  INT NOT NULL DEFAULT 1,
  UNIQUE KEY uk_equipment_code (code),
  KEY idx_equipment_cat (category)
) ENGINE=InnoDB COMMENT='设备设施台账';

-- ---------- 巡检计划 ----------
CREATE TABLE IF NOT EXISTS inspection_plan (
  id             INT PRIMARY KEY AUTO_INCREMENT,
  equipment_id   INT NOT NULL,
  equipment_name VARCHAR(80) NOT NULL DEFAULT '',
  check_item     VARCHAR(200) NOT NULL DEFAULT '' COMMENT '检查项',
  frequency      VARCHAR(20) NOT NULL DEFAULT 'WEEKLY' COMMENT 'DAILY/WEEKLY/MONTHLY',
  next_date      DATE DEFAULT NULL COMMENT '下次巡检日期',
  owner_id       INT DEFAULT NULL,
  owner_name     VARCHAR(50) DEFAULT '',
  enabled        TINYINT NOT NULL DEFAULT 1,
  community_id   INT NOT NULL DEFAULT 1,
  KEY idx_plan_equip (equipment_id),
  KEY idx_plan_next (next_date)
) ENGINE=InnoDB COMMENT='设备巡检计划';

-- ---------- 巡检记录 ----------
CREATE TABLE IF NOT EXISTS inspection_record (
  id             INT PRIMARY KEY AUTO_INCREMENT,
  plan_id        INT DEFAULT NULL,
  equipment_id   INT DEFAULT NULL,
  equipment_name VARCHAR(80) DEFAULT '',
  check_item     VARCHAR(200) DEFAULT '',
  inspector_id   INT DEFAULT NULL,
  inspector_name VARCHAR(50) DEFAULT '',
  check_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  result         VARCHAR(10) NOT NULL DEFAULT '正常' COMMENT '正常/异常',
  remark         VARCHAR(300) DEFAULT '',
  photos         TEXT,
  community_id   INT NOT NULL DEFAULT 1,
  KEY idx_insp_plan (plan_id),
  KEY idx_insp_time (check_time)
) ENGINE=InnoDB COMMENT='设备巡检记录';

-- ---------- 消防设施 ----------
CREATE TABLE IF NOT EXISTS fire_facility (
  id              INT PRIMARY KEY AUTO_INCREMENT,
  code            VARCHAR(30) NOT NULL,
  name            VARCHAR(80) NOT NULL,
  category        VARCHAR(20) NOT NULL DEFAULT '灭火器' COMMENT '灭火器/消火栓/喷淋/烟感/应急照明',
  location        VARCHAR(120) DEFAULT '',
  quantity        INT NOT NULL DEFAULT 1,
  expire_date     DATE DEFAULT NULL COMMENT '有效期至',
  last_check_date DATE DEFAULT NULL,
  status          VARCHAR(10) NOT NULL DEFAULT '正常' COMMENT '正常/临期/过期',
  remark          VARCHAR(200) DEFAULT '',
  community_id    INT NOT NULL DEFAULT 1,
  KEY idx_fire_cat (category)
) ENGINE=InnoDB COMMENT='消防设施台账';

-- ---------- 消防检查记录 ----------
CREATE TABLE IF NOT EXISTS fire_check (
  id             INT PRIMARY KEY AUTO_INCREMENT,
  facility_id    INT NOT NULL,
  facility_name  VARCHAR(80) DEFAULT '',
  checker_name   VARCHAR(50) DEFAULT '',
  check_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  result         VARCHAR(10) NOT NULL DEFAULT '正常',
  remark         VARCHAR(200) DEFAULT '',
  community_id   INT NOT NULL DEFAULT 1,
  KEY idx_firecheck_fac (facility_id)
) ENGINE=InnoDB COMMENT='消防设施检查记录';

-- ---------- 电梯年检 / 维保 ----------
CREATE TABLE IF NOT EXISTS elevator_check (
  id                    INT PRIMARY KEY AUTO_INCREMENT,
  elevator_code         VARCHAR(30) NOT NULL COMMENT '梯号',
  building              VARCHAR(10) NOT NULL DEFAULT '' COMMENT '楼栋',
  brand                 VARCHAR(50) DEFAULT '',
  maintenance_unit      VARCHAR(80) DEFAULT '' COMMENT '维保单位',
  last_check_date       DATE DEFAULT NULL COMMENT '上次年检',
  next_check_date       DATE DEFAULT NULL COMMENT '下次年检',
  next_maintenance_date DATE DEFAULT NULL COMMENT '下次维保',
  status                VARCHAR(20) NOT NULL DEFAULT '正常' COMMENT '正常/临期/超期',
  remark                VARCHAR(200) DEFAULT '',
  community_id          INT NOT NULL DEFAULT 1,
  KEY idx_elevator_next (next_check_date)
) ENGINE=InnoDB COMMENT='电梯年检与维保';

-- ---------- 设备维保/维修工单 ----------
CREATE TABLE IF NOT EXISTS maintenance_order (
  id             INT PRIMARY KEY AUTO_INCREMENT,
  order_no       VARCHAR(32) NOT NULL,
  equipment_id   INT DEFAULT NULL,
  equipment_name VARCHAR(80) DEFAULT '',
  title          VARCHAR(120) NOT NULL,
  fault_desc     VARCHAR(500) DEFAULT '',
  priority       TINYINT NOT NULL DEFAULT 0,
  status         TINYINT NOT NULL DEFAULT 0 COMMENT '0待处理 1处理中 2已完成',
  assignee_id    INT DEFAULT NULL,
  assignee_name  VARCHAR(50) DEFAULT '',
  plan_date      DATE DEFAULT NULL,
  finished_at    DATETIME DEFAULT NULL,
  result         VARCHAR(300) DEFAULT '',
  community_id   INT NOT NULL DEFAULT 1,
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_maint_status (status),
  KEY idx_maint_equip (equipment_id)
) ENGINE=InnoDB COMMENT='设备维保/维修工单';

-- ---------- 保安：排班 / 巡逻点 / 巡逻记录 / 访客 / 事件 ----------
CREATE TABLE IF NOT EXISTS security_shift (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  date         DATE NOT NULL,
  shift        VARCHAR(10) NOT NULL COMMENT 'MORNING/EVENING/NIGHT',
  staff_id     INT DEFAULT NULL,
  staff_name   VARCHAR(50) DEFAULT '',
  post         VARCHAR(50) DEFAULT '门岗',
  phone        VARCHAR(20) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_secshift_date (date)
) ENGINE=InnoDB COMMENT='保安排班';

CREATE TABLE IF NOT EXISTS patrol_point (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  name         VARCHAR(60) NOT NULL,
  location     VARCHAR(120) DEFAULT '',
  area         VARCHAR(30) DEFAULT '',
  sort_no      INT NOT NULL DEFAULT 0,
  enabled      TINYINT NOT NULL DEFAULT 1,
  community_id INT NOT NULL DEFAULT 1
) ENGINE=InnoDB COMMENT='巡逻点位';

CREATE TABLE IF NOT EXISTS patrol_record (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  point_id     INT DEFAULT NULL,
  point_name   VARCHAR(60) DEFAULT '',
  guard_id     INT DEFAULT NULL,
  guard_name   VARCHAR(50) DEFAULT '',
  patrol_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status       VARCHAR(10) NOT NULL DEFAULT '正常' COMMENT '正常/异常',
  remark       VARCHAR(200) DEFAULT '',
  photos       TEXT,
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_patrol_time (patrol_time)
) ENGINE=InnoDB COMMENT='巡逻打卡记录';

CREATE TABLE IF NOT EXISTS visitor (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  visitor_name VARCHAR(50) NOT NULL,
  phone        VARCHAR(20) DEFAULT '',
  reason       VARCHAR(100) DEFAULT '',
  owner_name   VARCHAR(50) DEFAULT '',
  owner_room   VARCHAR(60) DEFAULT '' COMMENT '受访业主房号',
  plate_no     VARCHAR(20) DEFAULT '',
  visit_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  leave_time   DATETIME DEFAULT NULL,
  status       VARCHAR(10) NOT NULL DEFAULT '在访' COMMENT '在访/已离开/已婉拒',
  handler      VARCHAR(50) DEFAULT '',
  remark       VARCHAR(200) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_visitor_time (visit_time)
) ENGINE=InnoDB COMMENT='访客登记';

CREATE TABLE IF NOT EXISTS security_event (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  title        VARCHAR(100) NOT NULL,
  type         VARCHAR(20) NOT NULL DEFAULT '其他' COMMENT '纠纷/可疑人员/车辆/设施/火情/其他',
  level        VARCHAR(10) NOT NULL DEFAULT '一般' COMMENT '一般/紧急',
  location     VARCHAR(120) DEFAULT '',
  description  VARCHAR(500) DEFAULT '',
  reporter     VARCHAR(50) DEFAULT '',
  status       TINYINT NOT NULL DEFAULT 0 COMMENT '0待处理 1处理中 2已处置',
  handler      VARCHAR(50) DEFAULT '',
  result       VARCHAR(300) DEFAULT '',
  photos       TEXT,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  handled_at   DATETIME DEFAULT NULL,
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_secevent_status (status)
) ENGINE=InnoDB COMMENT='保安事件上报';

-- ---------- 绿化养护 ----------
CREATE TABLE IF NOT EXISTS greening_area (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  name         VARCHAR(80) NOT NULL,
  location     VARCHAR(120) DEFAULT '',
  area_sqm     DECIMAL(8,1) NOT NULL DEFAULT 0,
  plant_type   VARCHAR(100) DEFAULT '',
  manager_name VARCHAR(50) DEFAULT '',
  status       VARCHAR(10) NOT NULL DEFAULT '良好' COMMENT '良好/一般/需养护',
  community_id INT NOT NULL DEFAULT 1
) ENGINE=InnoDB COMMENT='绿化区域台账';

CREATE TABLE IF NOT EXISTS greening_task (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  title        VARCHAR(120) NOT NULL,
  area_id      INT DEFAULT NULL,
  area_name    VARCHAR(80) DEFAULT '',
  type         VARCHAR(20) NOT NULL DEFAULT '浇水' COMMENT '修剪/施肥/浇水/病虫害/补种',
  plan_date    DATE DEFAULT NULL,
  assignee_id  INT DEFAULT NULL,
  assignee_name VARCHAR(50) DEFAULT '',
  status       TINYINT NOT NULL DEFAULT 0 COMMENT '0待执行 1进行中 2已完成',
  cycle       VARCHAR(30) DEFAULT '' COMMENT '周期说明',
  remark       VARCHAR(200) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_greentask_status (status)
) ENGINE=InnoDB COMMENT='绿化养护任务';

CREATE TABLE IF NOT EXISTS greening_record (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  task_id       INT DEFAULT NULL,
  task_title    VARCHAR(120) DEFAULT '',
  executor_id   INT DEFAULT NULL,
  executor_name VARCHAR(50) DEFAULT '',
  execute_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  result        VARCHAR(10) NOT NULL DEFAULT '完成' COMMENT '完成/异常',
  remark        VARCHAR(300) DEFAULT '',
  photos        TEXT,
  community_id  INT NOT NULL DEFAULT 1,
  KEY idx_greenrec_task (task_id)
) ENGINE=InnoDB COMMENT='绿化养护记录';

-- ---------- 业主档案扩展 ----------
CREATE TABLE IF NOT EXISTS owner_member (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  owner_id     INT NOT NULL,
  name         VARCHAR(50) NOT NULL,
  relation     VARCHAR(20) DEFAULT '家属' COMMENT '关系：家属/租户/配偶/子女等',
  phone        VARCHAR(20) DEFAULT '',
  id_last4     VARCHAR(4) DEFAULT '',
  move_in_date DATE DEFAULT NULL,
  is_tenant    TINYINT NOT NULL DEFAULT 0,
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_member_owner (owner_id)
) ENGINE=InnoDB COMMENT='业主家庭成员/租户';

CREATE TABLE IF NOT EXISTS owner_pet (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  owner_id     INT NOT NULL,
  pet_type     VARCHAR(20) DEFAULT '犬',
  name         VARCHAR(50) DEFAULT '',
  breed        VARCHAR(50) DEFAULT '',
  vaccine_date DATE DEFAULT NULL,
  license_no   VARCHAR(40) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_pet_owner (owner_id)
) ENGINE=InnoDB COMMENT='业主宠物登记';

CREATE TABLE IF NOT EXISTS owner_change_log (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  owner_id     INT NOT NULL,
  field_name   VARCHAR(50) NOT NULL,
  old_value    VARCHAR(200) DEFAULT '',
  new_value    VARCHAR(200) DEFAULT '',
  remark       VARCHAR(200) DEFAULT '',
  operator     VARCHAR(50) DEFAULT '',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_ownerlog_owner (owner_id)
) ENGINE=InnoDB COMMENT='业主档案变更记录';

-- ---------- 车辆出入 ----------
CREATE TABLE IF NOT EXISTS parking_space (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  code         VARCHAR(20) NOT NULL COMMENT '车位编号',
  area         VARCHAR(30) DEFAULT '' COMMENT '区域',
  type         VARCHAR(10) NOT NULL DEFAULT '地下' COMMENT '地上/地下',
  status       VARCHAR(10) NOT NULL DEFAULT '空闲' COMMENT '空闲/已绑定/维修',
  plate_no     VARCHAR(20) DEFAULT '',
  owner_name   VARCHAR(50) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_space_code (code)
) ENGINE=InnoDB COMMENT='车位台账';

CREATE TABLE IF NOT EXISTS vehicle (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  plate_no     VARCHAR(20) NOT NULL,
  owner_id     INT DEFAULT NULL,
  owner_name   VARCHAR(50) DEFAULT '',
  type         VARCHAR(10) NOT NULL DEFAULT '月租' COMMENT '月租/临停/访客',
  space_code   VARCHAR(20) DEFAULT '',
  phone        VARCHAR(20) DEFAULT '',
  valid_until  DATE DEFAULT NULL COMMENT '月租有效期至',
  status       VARCHAR(20) NOT NULL DEFAULT '正常' COMMENT '正常/即将到期/已过期/黑名单',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_vehicle_plate (plate_no)
) ENGINE=InnoDB COMMENT='车辆档案';

CREATE TABLE IF NOT EXISTS vehicle_access_log (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  plate_no     VARCHAR(20) NOT NULL,
  access_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  direction    VARCHAR(4) NOT NULL COMMENT 'IN入场/OUT出场',
  gate         VARCHAR(30) DEFAULT '南门' COMMENT '通道/门岗',
  way          VARCHAR(20) DEFAULT '月租自动' COMMENT '月租自动/临停/访客登记/人工放行',
  fee          DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '临停费用',
  remark       VARCHAR(200) DEFAULT '',
  operator     VARCHAR(50) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_access_time (access_time),
  KEY idx_access_plate (plate_no)
) ENGINE=InnoDB COMMENT='车辆出入记录';
