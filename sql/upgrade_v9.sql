-- v9 增量结构（幂等）：在已有数据库执行一次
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
