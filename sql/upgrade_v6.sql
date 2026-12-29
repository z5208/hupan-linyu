-- v8 增量结构（幂等）：巡逻人员排班。在已有数据库执行一次。
USE hupan_linyu;
-- 巡逻人员排班（v8）
CREATE TABLE IF NOT EXISTS patrol_shift (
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
