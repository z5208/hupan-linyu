-- ============================================================
-- 湖畔林语后勤管理平台 · 数据库结构（MySQL 8）
-- 依据《项目概要》§8：8 张业务表 + 为支撑 5 类角色登录与
-- 前端功能（公告/优先级等级配置）扩展的 3 张支撑表
-- 约定：工单状态 0待处理/1处理中/2已完成；紧急程度 0普通/1紧急/2特急
-- ============================================================

CREATE DATABASE IF NOT EXISTS hupan_linyu DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hupan_linyu;

-- ---------- 账号表（扩展：支撑 5 类角色登录；密码 MD5 摘要存储） ----------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '账号ID',
  username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录账号',
  password    VARCHAR(64)  NOT NULL COMMENT '密码（MD5 摘要）',
  name        VARCHAR(50)  NOT NULL COMMENT '姓名',
  phone       VARCHAR(20)  DEFAULT '' COMMENT '联系电话',
  role        VARCHAR(20)  NOT NULL COMMENT '角色：sysadmin/logistics/worker/owner',
  enabled     TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间'
) ENGINE=InnoDB COMMENT='系统账号表（扩展表）';

-- ---------- 业主基本信息表 ----------
DROP TABLE IF EXISTS owner;
CREATE TABLE owner (
  id             INT PRIMARY KEY AUTO_INCREMENT COMMENT '业主ID',
  user_id        INT NOT NULL COMMENT '账号ID（sys_user.id）',
  name           VARCHAR(50) NOT NULL COMMENT '姓名',
  building       VARCHAR(10) NOT NULL COMMENT '楼栋编号（B1~B6）',
  room           VARCHAR(50) NOT NULL COMMENT '房号',
  phone          VARCHAR(20) DEFAULT '' COMMENT '手机号',
  registered_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  KEY idx_owner_user (user_id)
) ENGINE=InnoDB COMMENT='业主基本信息表';

-- ---------- 维修人员信息表 ----------
DROP TABLE IF EXISTS worker;
CREATE TABLE worker (
  id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '维修人员ID',
  user_id     INT NOT NULL COMMENT '账号ID（sys_user.id）',
  name        VARCHAR(50) NOT NULL COMMENT '姓名',
  trade       VARCHAR(50) DEFAULT '' COMMENT '工种',
  phone       VARCHAR(20) DEFAULT '' COMMENT '联系电话',
  skill_level VARCHAR(20) DEFAULT '中级工' COMMENT '技能等级',
  KEY idx_worker_user (user_id)
) ENGINE=InnoDB COMMENT='维修人员信息表';

-- ---------- 报修工单表 ----------
DROP TABLE IF EXISTS repair_order;
CREATE TABLE repair_order (
  id                  INT PRIMARY KEY AUTO_INCREMENT COMMENT '工单ID',
  order_no            VARCHAR(32) NOT NULL UNIQUE COMMENT '工单号',
  owner_id            INT NOT NULL COMMENT '业主编号',
  owner_name          VARCHAR(50) NOT NULL COMMENT '业主姓名',
  building            VARCHAR(10) NOT NULL COMMENT '楼栋',
  room                VARCHAR(50) NOT NULL COMMENT '房号',
  fault_type          VARCHAR(30) NOT NULL COMMENT '故障类型',
  description         VARCHAR(500) NOT NULL COMMENT '故障描述',
  photos              TEXT COMMENT '故障照片（JSON 数组）',
  priority            TINYINT NOT NULL DEFAULT 0 COMMENT '紧急程度 0普通/1紧急/2特急',
  status              TINYINT NOT NULL DEFAULT 0 COMMENT '工单状态 0待处理/1处理中/2已完成',
  draft               TINYINT NOT NULL DEFAULT 0 COMMENT '1草稿（未提交）',
  assigned_worker_id  INT DEFAULT NULL COMMENT '指派维修人员ID',
  assigned_worker_name VARCHAR(50) DEFAULT '' COMMENT '指派维修人员姓名',
  accepted_at         DATETIME DEFAULT NULL COMMENT '接单时间',
  dispatched_at       DATETIME DEFAULT NULL COMMENT '派单时间',
  started_at          DATETIME DEFAULT NULL COMMENT '开始维修时间',
  finished_at         DATETIME DEFAULT NULL COMMENT '完成时间',
  archive_id          INT DEFAULT NULL COMMENT '留档ID',
  log                 TEXT COMMENT '操作日志（JSON 数组）',
  created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  KEY idx_order_status (status, priority, created_at),
  KEY idx_order_owner (owner_id),
  KEY idx_order_building (building),
  KEY idx_order_worker (assigned_worker_id)
) ENGINE=InnoDB COMMENT='报修工单表';

-- ---------- 仓库物资表 ----------
DROP TABLE IF EXISTS warehouse_item;
CREATE TABLE warehouse_item (
  id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '物资ID',
  code        VARCHAR(20) NOT NULL UNIQUE COMMENT '物资编码',
  name        VARCHAR(50) NOT NULL COMMENT '名称',
  category    VARCHAR(30) DEFAULT '其他' COMMENT '类别',
  spec        VARCHAR(50) DEFAULT '-' COMMENT '规格型号',
  unit        VARCHAR(10) DEFAULT '件' COMMENT '单位',
  stock       INT NOT NULL DEFAULT 0 COMMENT '库存数量',
  threshold   INT NOT NULL DEFAULT 5 COMMENT '预警阈值',
  price       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价（元）',
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB COMMENT='仓库物资表';

-- ---------- 出入库流水表 ----------
DROP TABLE IF EXISTS stock_flow;
CREATE TABLE stock_flow (
  id               INT PRIMARY KEY AUTO_INCREMENT COMMENT '流水ID',
  item_id          INT NOT NULL COMMENT '物资编号',
  item_name        VARCHAR(50) NOT NULL COMMENT '物资名称（冗余）',
  type             VARCHAR(10) NOT NULL COMMENT '类型：in进货/out领用/check盘点',
  qty              INT NOT NULL COMMENT '数量（领用为负）',
  operator_name    VARCHAR(50) NOT NULL COMMENT '经办人',
  related_order_no VARCHAR(32) DEFAULT '' COMMENT '关联工单号',
  note             VARCHAR(100) DEFAULT '' COMMENT '备注',
  time             DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '时间',
  KEY idx_flow_item (item_id),
  KEY idx_flow_time (time)
) ENGINE=InnoDB COMMENT='出入库流水表';

-- ---------- 维修留档表 ----------
DROP TABLE IF EXISTS repair_archive;
CREATE TABLE repair_archive (
  id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '留档ID',
  order_id     INT NOT NULL COMMENT '工单ID',
  order_no     VARCHAR(32) NOT NULL COMMENT '工单号',
  worker_id    INT DEFAULT NULL COMMENT '维修人员ID',
  worker_name  VARCHAR(50) NOT NULL COMMENT '维修人员姓名',
  content      VARCHAR(1000) NOT NULL COMMENT '维修内容',
  materials    TEXT COMMENT '使用物资（JSON 数组）',
  repair_time  DATETIME NOT NULL COMMENT '维修时间',
  photos       TEXT COMMENT '照片（JSON 数组）',
  KEY idx_archive_order (order_id),
  KEY idx_archive_time (repair_time)
) ENGINE=InnoDB COMMENT='维修留档表';

-- ---------- 业主评价表 ----------
DROP TABLE IF EXISTS evaluation;
CREATE TABLE evaluation (
  id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '评价ID',
  order_id     INT NOT NULL COMMENT '工单ID',
  order_no     VARCHAR(32) NOT NULL COMMENT '工单号',
  owner_name   VARCHAR(50) NOT NULL COMMENT '业主姓名',
  score        TINYINT NOT NULL COMMENT '评分 1-5 星',
  content      VARCHAR(500) DEFAULT '' COMMENT '评价内容',
  time         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  follow_up    TINYINT NOT NULL DEFAULT 0 COMMENT '1待回访整改（低分≤2星触发）',
  follow_up_note VARCHAR(200) DEFAULT '' COMMENT '整改说明',
  KEY idx_eval_order (order_id)
) ENGINE=InnoDB COMMENT='业主评价表';

-- ---------- 排班表 ----------
DROP TABLE IF EXISTS schedule;
CREATE TABLE schedule (
  id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '排班ID',
  worker_id    INT NOT NULL COMMENT '维修人员ID',
  worker_name  VARCHAR(50) NOT NULL COMMENT '维修人员姓名（冗余）',
  date         DATE NOT NULL COMMENT '值班日期',
  shift        VARCHAR(10) NOT NULL COMMENT '班次：MORNING早/EVENING晚/NIGHT夜',
  phone        VARCHAR(20) DEFAULT '' COMMENT '联系电话',
  note         VARCHAR(100) DEFAULT '' COMMENT '备注（临时加派等）',
  adjusted     TINYINT NOT NULL DEFAULT 0 COMMENT '1已调班/加派',
  UNIQUE KEY uk_schedule (worker_id, date, shift),
  KEY idx_schedule_date (date)
) ENGINE=InnoDB COMMENT='排班表';

-- ---------- 公告表（扩展：门户首页公告） ----------
DROP TABLE IF EXISTS notice;
CREATE TABLE notice (
  id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '公告ID',
  title       VARCHAR(100) NOT NULL COMMENT '标题',
  content     VARCHAR(1000) NOT NULL COMMENT '内容',
  top         TINYINT NOT NULL DEFAULT 0 COMMENT '1置顶',
  time        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间'
) ENGINE=InnoDB COMMENT='公告表（扩展表）';

-- ---------- 突发情况优先级等级表（扩展：等级配置可编辑） ----------
DROP TABLE IF EXISTS urgent_level;
CREATE TABLE urgent_level (
  id             INT PRIMARY KEY AUTO_INCREMENT COMMENT '等级ID',
  level_key      VARCHAR(30) NOT NULL UNIQUE COMMENT '等级键（URGENT/EMERGENCY/NORMAL/自定义）',
  label          VARCHAR(20) NOT NULL COMMENT '等级名称（特急/紧急/一般）',
  color          VARCHAR(10) NOT NULL DEFAULT '#f56c6c' COMMENT '标志色',
  response_hours DECIMAL(4,1) NOT NULL DEFAULT 4 COMMENT '响应时限（小时）',
  description    VARCHAR(200) DEFAULT '' COMMENT '说明',
  enabled        TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用'
) ENGINE=InnoDB COMMENT='突发情况优先级等级表（扩展表）';
-- ============================================================
-- v2 结构（多小区 / 字典 / 模板 / 消息 / 附件 / 申诉 / 回访 / 取消 / 安全）
-- 全新安装：本段随 schema.sql 一起创建；重复执行 schema.sql 会重建这些表
-- ============================================================
DROP TABLE IF EXISTS follow_up_record;
DROP TABLE IF EXISTS evaluation_appeal;
DROP TABLE IF EXISTS upload_file;
DROP TABLE IF EXISTS message;
DROP TABLE IF EXISTS fault_template;
DROP TABLE IF EXISTS sys_dict;
DROP TABLE IF EXISTS community;
-- ============================================================
-- 湖畔林语后勤管理平台 · v2 升级脚本（在 schema.sql 之后执行一次）
-- 新增：多小区、数据字典、报修模板、站内消息、附件、评价申诉、回访记录
-- 扩展：工单取消字段、登录安全字段、列表/流水索引、评价唯一约束
-- 说明：本脚本只执行一次；全新安装请直接执行 schema.sql（已含 v2 结构）
-- ============================================================

-- ---------- 1. 多小区/项目 ----------
CREATE TABLE IF NOT EXISTS community (
  id       INT PRIMARY KEY AUTO_INCREMENT COMMENT '小区ID',
  code     VARCHAR(20) NOT NULL UNIQUE COMMENT '小区编码',
  name     VARCHAR(50) NOT NULL COMMENT '小区名称',
  address  VARCHAR(200) DEFAULT '' COMMENT '地址',
  enabled  TINYINT NOT NULL DEFAULT 1 COMMENT '1启用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='小区/项目（多小区维度）';

-- ---------- 2. 数据字典（故障类型/楼栋） ----------
CREATE TABLE IF NOT EXISTS sys_dict (
  id        INT PRIMARY KEY AUTO_INCREMENT,
  dict_type VARCHAR(30) NOT NULL COMMENT '字典类型：fault_type/building',
  dict_key  VARCHAR(50) NOT NULL COMMENT '键',
  dict_value VARCHAR(50) NOT NULL COMMENT '显示值',
  sort_no   INT NOT NULL DEFAULT 0,
  enabled   TINYINT NOT NULL DEFAULT 1,
  UNIQUE KEY uk_dict (dict_type, dict_key)
) ENGINE=InnoDB COMMENT='系统字典';

-- ---------- 3. 报修模板 / 常见故障知识库 ----------
CREATE TABLE IF NOT EXISTS fault_template (
  id         INT PRIMARY KEY AUTO_INCREMENT,
  fault_type VARCHAR(30) NOT NULL COMMENT '适用故障类型',
  title      VARCHAR(100) NOT NULL COMMENT '模板标题',
  content    VARCHAR(500) NOT NULL COMMENT '预填描述',
  sort_no    INT NOT NULL DEFAULT 0,
  enabled    TINYINT NOT NULL DEFAULT 1,
  KEY idx_tpl_type (fault_type)
) ENGINE=InnoDB COMMENT='报修模板/常见故障';

-- ---------- 4. 站内消息 ----------
CREATE TABLE IF NOT EXISTS message (
  id             INT PRIMARY KEY AUTO_INCREMENT,
  community_id   INT NOT NULL DEFAULT 1,
  recipient_id   INT NOT NULL COMMENT '接收人（sys_user.id）',
  recipient_role VARCHAR(20) NOT NULL DEFAULT '' COMMENT '接收角色',
  type           VARCHAR(20) NOT NULL COMMENT 'dispatch/complete/evaluation/overdue/system',
  title          VARCHAR(100) NOT NULL,
  content        VARCHAR(500) DEFAULT '',
  biz_type       VARCHAR(20) DEFAULT '' COMMENT '关联业务类型',
  biz_id         INT DEFAULT NULL COMMENT '关联业务ID',
  read_flag      TINYINT NOT NULL DEFAULT 0 COMMENT '1已读',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_msg_recipient (recipient_id, read_flag, created_at)
) ENGINE=InnoDB COMMENT='站内消息';

-- ---------- 5. 附件 ----------
CREATE TABLE IF NOT EXISTS upload_file (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  community_id  INT NOT NULL DEFAULT 1,
  biz_type      VARCHAR(20) NOT NULL COMMENT 'repair_order/archive/notice',
  biz_id        INT DEFAULT NULL,
  file_name     VARCHAR(200) NOT NULL COMMENT '原始文件名',
  file_path     VARCHAR(300) NOT NULL COMMENT '访问路径',
  file_size     INT DEFAULT 0,
  content_type  VARCHAR(100) DEFAULT '',
  uploader_id   INT DEFAULT NULL,
  uploader_name VARCHAR(50) DEFAULT '',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_file_biz (biz_type, biz_id)
) ENGINE=InnoDB COMMENT='上传附件';

-- ---------- 6. 评价申诉 ----------
CREATE TABLE IF NOT EXISTS evaluation_appeal (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  evaluation_id INT NOT NULL,
  applicant_name VARCHAR(50) NOT NULL,
  reason        VARCHAR(500) NOT NULL,
  status        TINYINT NOT NULL DEFAULT 0 COMMENT '0待处理/1已受理/2已驳回',
  reply         VARCHAR(500) DEFAULT '',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  handled_at    DATETIME DEFAULT NULL,
  KEY idx_appeal_eval (evaluation_id)
) ENGINE=InnoDB COMMENT='评价申诉';

-- ---------- 7. 回访整改记录 ----------
CREATE TABLE IF NOT EXISTS follow_up_record (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  evaluation_id INT NOT NULL,
  operator_name VARCHAR(50) NOT NULL,
  result        VARCHAR(50) NOT NULL COMMENT '已联系/已整改/已闭环/无法联系',
  note          VARCHAR(500) DEFAULT '',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_follow_eval (evaluation_id)
) ENGINE=InnoDB COMMENT='回访整改记录';

-- ---------- 8. 业务表增加小区维度 ----------
ALTER TABLE owner          ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID', ADD KEY idx_owner_community (community_id);
ALTER TABLE worker         ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID', ADD KEY idx_worker_community (community_id);
ALTER TABLE repair_order   ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID', ADD KEY idx_order_community (community_id);
ALTER TABLE warehouse_item ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID', ADD KEY idx_item_community (community_id);
ALTER TABLE stock_flow     ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID';
ALTER TABLE repair_archive ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID';
ALTER TABLE evaluation     ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID';
ALTER TABLE schedule       ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID';
ALTER TABLE notice         ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '小区ID';
ALTER TABLE sys_user       ADD COLUMN community_id INT NOT NULL DEFAULT 1 COMMENT '所属小区（0=全小区/系统管理员）';

-- ---------- 9. 工单取消 ----------
ALTER TABLE repair_order
  ADD COLUMN cancel_at     DATETIME DEFAULT NULL COMMENT '取消时间',
  ADD COLUMN cancel_reason VARCHAR(200) DEFAULT '' COMMENT '取消原因',
  ADD COLUMN cancel_by     VARCHAR(50) DEFAULT '' COMMENT '取消人';

-- ---------- 10. 登录安全 ----------
ALTER TABLE sys_user
  MODIFY COLUMN password VARCHAR(120) NOT NULL COMMENT '密码（pbkdf2$迭代$盐$摘要 或 兼容旧 MD5）',
  ADD COLUMN fail_count INT NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
  ADD COLUMN lock_until DATETIME DEFAULT NULL COMMENT '锁定截止时间';

-- ---------- 11. 索引优化 ----------
ALTER TABLE repair_order ADD KEY idx_order_draft_priority (draft, priority, created_at);
ALTER TABLE stock_flow   ADD KEY idx_flow_type_time (type, time);

-- ---------- 12. 评价唯一约束（一单一评） ----------
ALTER TABLE evaluation DROP INDEX idx_eval_order;
ALTER TABLE evaluation ADD UNIQUE KEY uk_eval_order (order_id);

-- ---------- 13. 公告支持富文本 ----------
ALTER TABLE notice MODIFY COLUMN content MEDIUMTEXT NOT NULL COMMENT '公告内容（支持 HTML 富文本）';

-- ---------- 14. 初始小区 ----------
INSERT IGNORE INTO community (id, code, name, address) VALUES
  (1, 'HPHY', '湖畔林语小区', '九江市濂溪区湖畔路 18 号'),
  (2, 'HPHY-2', '湖畔林语二期', '九江市濂溪区湖畔路 88 号');


-- ============================================================
-- v5 结构：完整后勤平台（设备/巡检/消防/电梯/维保 · 保安 · 绿化 · 业主档案 · 车辆 · 工作人员档案）
-- 重复执行 schema.sql 时先清理 v5 表再重建
-- ============================================================
DROP TABLE IF EXISTS staff_certificate;
DROP TABLE IF EXISTS staff;
DROP TABLE IF EXISTS inspection_record;
DROP TABLE IF EXISTS inspection_plan;
DROP TABLE IF EXISTS equipment;
DROP TABLE IF EXISTS fire_check;
DROP TABLE IF EXISTS fire_facility;
DROP TABLE IF EXISTS elevator_check;
DROP TABLE IF EXISTS maintenance_order;
DROP TABLE IF EXISTS security_shift;
DROP TABLE IF EXISTS patrol_record;
DROP TABLE IF EXISTS patrol_point;
DROP TABLE IF EXISTS visitor;
DROP TABLE IF EXISTS security_event;
DROP TABLE IF EXISTS greening_record;
DROP TABLE IF EXISTS greening_task;
DROP TABLE IF EXISTS greening_area;
DROP TABLE IF EXISTS owner_member;
DROP TABLE IF EXISTS owner_pet;
DROP TABLE IF EXISTS owner_change_log;
DROP TABLE IF EXISTS vehicle_access_log;
DROP TABLE IF EXISTS vehicle;
DROP TABLE IF EXISTS parking_space;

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

-- ============================================================
-- v8 结构：巡逻人员排班（保安管理 · 巡逻排班）
-- ============================================================
DROP TABLE IF EXISTS patrol_shift;
-- 巡逻人员排班（v8）
CREATE TABLE patrol_shift (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  date         DATE NOT NULL COMMENT '巡逻日期',
  shift        VARCHAR(10) NOT NULL COMMENT 'MORNING/EVE/NIGHT 班次',
  staff_id     INT NOT NULL COMMENT '巡逻人员ID（staff.id）',
  staff_name   VARCHAR(50) NOT NULL DEFAULT '' COMMENT '巡逻人员姓名',
  area         VARCHAR(30) NOT NULL DEFAULT 'A区' COMMENT '巡逻区域：A区/B区/C区/全区',
  phone        VARCHAR(20) NOT NULL DEFAULT '' COMMENT '联系电话',
  note         VARCHAR(200) NOT NULL DEFAULT '' COMMENT '备注',
  community_id INT NOT NULL DEFAULT 1,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_pshift_date (date),
  KEY idx_pshift_staff (staff_id),
  UNIQUE KEY uk_pshift (date, shift, staff_id)
) ENGINE=InnoDB COMMENT='巡逻人员排班';


-- ============================================================
-- v9 结构：小区综合治理（楼栋档案 / 物业收费 / 装修备案 / 业主议事投票）
-- ============================================================
DROP TABLE IF EXISTS vote_ballot;
DROP TABLE IF EXISTS vote_option;
DROP TABLE IF EXISTS vote;
DROP TABLE IF EXISTS renovation;
DROP TABLE IF EXISTS fee_bill;
DROP TABLE IF EXISTS fee_standard;
DROP TABLE IF EXISTS building;

-- ============================================================
-- 湖畔林语后勤管理平台 · v9 结构增量
-- 小区综合治理：楼栋档案 / 物业收费 / 装修备案 / 业主议事投票
-- 说明：仅新增表，不修改既有表；可在已有库上重复执行（CREATE TABLE IF NOT EXISTS）。
-- ============================================================

-- ---------- 楼栋档案（一栋一档） ----------
CREATE TABLE IF NOT EXISTS building (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  code          VARCHAR(10) NOT NULL COMMENT '楼栋编号 B1~B35',
  name          VARCHAR(30) NOT NULL COMMENT '楼栋名称',
  zone          VARCHAR(10) NOT NULL DEFAULT 'A区' COMMENT '所属分区 A区/B区/C区',
  units         INT NOT NULL DEFAULT 2 COMMENT '单元数',
  floors        INT NOT NULL DEFAULT 18 COMMENT '楼层数',
  households    INT NOT NULL DEFAULT 0 COMMENT '规划户数',
  area          DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '建筑面积（㎡）',
  built_year    INT DEFAULT NULL COMMENT '建成年份',
  worker_id     INT DEFAULT NULL COMMENT '责任维修人员ID',
  worker_name   VARCHAR(50) DEFAULT '' COMMENT '责任维修人员',
  grid_manager  VARCHAR(50) DEFAULT '' COMMENT '网格管家',
  manager_phone VARCHAR(20) DEFAULT '' COMMENT '管家联系电话',
  status        TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0停用',
  remark        VARCHAR(200) DEFAULT '',
  community_id  INT NOT NULL DEFAULT 1,
  UNIQUE KEY uk_building_code (code),
  KEY idx_building_zone (zone)
) ENGINE=InnoDB COMMENT='楼栋档案';

-- ---------- 收费标准 ----------
CREATE TABLE IF NOT EXISTS fee_standard (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  fee_type     VARCHAR(30) NOT NULL COMMENT '费用类型',
  unit_price   DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价',
  unit         VARCHAR(20) DEFAULT '' COMMENT '计价单位',
  cycle        VARCHAR(20) DEFAULT '月' COMMENT '计费周期',
  remark       VARCHAR(200) DEFAULT '',
  enabled      TINYINT NOT NULL DEFAULT 1,
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_feestd_type (fee_type)
) ENGINE=InnoDB COMMENT='物业收费标准';

-- ---------- 物业收费账单 ----------
CREATE TABLE IF NOT EXISTS fee_bill (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  bill_no      VARCHAR(40) NOT NULL COMMENT '账单编号',
  owner_id     INT NOT NULL COMMENT '业主ID',
  owner_name   VARCHAR(50) NOT NULL DEFAULT '',
  building     VARCHAR(10) NOT NULL DEFAULT '',
  room         VARCHAR(60) NOT NULL DEFAULT '',
  fee_type     VARCHAR(30) NOT NULL DEFAULT '物业费' COMMENT '物业费/水费/电费/车位管理费/装修垃圾清运费',
  period       VARCHAR(10) NOT NULL DEFAULT '' COMMENT '账期 yyyy-MM',
  amount       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '应缴金额',
  paid_amount  DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实缴金额',
  status       TINYINT NOT NULL DEFAULT 0 COMMENT '0待缴 1已缴',
  due_date     DATE DEFAULT NULL COMMENT '应缴截止日',
  paid_at      DATETIME DEFAULT NULL COMMENT '缴费时间',
  pay_method   VARCHAR(20) DEFAULT '' COMMENT '微信/支付宝/物业前台/银行卡',
  remark       VARCHAR(200) DEFAULT '',
  community_id INT NOT NULL DEFAULT 1,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_bill_no (bill_no),
  KEY idx_bill_owner (owner_id),
  KEY idx_bill_status (status, due_date),
  KEY idx_bill_period (period),
  KEY idx_bill_type (fee_type)
) ENGINE=InnoDB COMMENT='物业收费账单';

-- ---------- 装修备案 ----------
CREATE TABLE IF NOT EXISTS renovation (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  apply_no     VARCHAR(40) NOT NULL COMMENT '备案编号',
  owner_id     INT NOT NULL COMMENT '业主ID',
  owner_name   VARCHAR(50) NOT NULL DEFAULT '',
  building     VARCHAR(10) NOT NULL DEFAULT '',
  room         VARCHAR(60) NOT NULL DEFAULT '',
  phone        VARCHAR(20) DEFAULT '',
  company      VARCHAR(100) DEFAULT '' COMMENT '装修公司/施工队',
  content      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '装修内容',
  start_date   DATE DEFAULT NULL COMMENT '计划开工日期',
  end_date     DATE DEFAULT NULL COMMENT '计划完工日期',
  deposit      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '装修押金',
  status       TINYINT NOT NULL DEFAULT 0 COMMENT '0待审核 1施工中 2已完工 3已驳回',
  reviewer     VARCHAR(50) DEFAULT '' COMMENT '审核人',
  review_note  VARCHAR(500) DEFAULT '' COMMENT '审核/验收说明',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_at  DATETIME DEFAULT NULL,
  finished_at  DATETIME DEFAULT NULL,
  community_id INT NOT NULL DEFAULT 1,
  UNIQUE KEY uk_reno_apply (apply_no),
  KEY idx_reno_owner (owner_id),
  KEY idx_reno_status (status)
) ENGINE=InnoDB COMMENT='装修备案';

-- ---------- 业主议事投票 ----------
CREATE TABLE IF NOT EXISTS vote (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  title        VARCHAR(120) NOT NULL COMMENT '议题标题',
  description  VARCHAR(1000) DEFAULT '' COMMENT '议题说明',
  start_date   DATE NOT NULL COMMENT '开始日期',
  end_date     DATE NOT NULL COMMENT '截止日期',
  status       TINYINT NOT NULL DEFAULT 1 COMMENT '0未开始 1进行中 2已结束',
  created_by   VARCHAR(50) DEFAULT '' COMMENT '发起人',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  community_id INT NOT NULL DEFAULT 1,
  KEY idx_vote_status (status, end_date)
) ENGINE=InnoDB COMMENT='业主议事投票';

CREATE TABLE IF NOT EXISTS vote_option (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  vote_id      INT NOT NULL,
  label        VARCHAR(200) NOT NULL COMMENT '选项文本',
  sort_no      INT NOT NULL DEFAULT 0,
  KEY idx_voteopt_vote (vote_id)
) ENGINE=InnoDB COMMENT='投票选项';

CREATE TABLE IF NOT EXISTS vote_ballot (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  vote_id      INT NOT NULL,
  option_id    INT NOT NULL,
  owner_id     INT NOT NULL,
  owner_name   VARCHAR(50) DEFAULT '',
  building     VARCHAR(10) DEFAULT '',
  room         VARCHAR(60) DEFAULT '',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  community_id INT NOT NULL DEFAULT 1,
  UNIQUE KEY uk_ballot_owner (vote_id, owner_id),
  KEY idx_ballot_option (option_id)
) ENGINE=InnoDB COMMENT='业主投票记录';
