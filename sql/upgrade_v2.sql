-- ============================================================
-- 湖畔林语后勤管理平台 · v2 升级脚本（在 schema.sql 之后执行一次）
-- 新增：多小区、数据字典、报修模板、站内消息、附件、评价申诉、回访记录
-- 扩展：工单取消字段、登录安全字段、列表/流水索引、评价唯一约束
-- 说明：本脚本只执行一次；全新安装请直接执行 schema.sql（已含 v2 结构）
-- ============================================================
USE hupan_linyu;
SET NAMES utf8mb4;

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