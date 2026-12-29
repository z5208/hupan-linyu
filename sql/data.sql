-- ============================================================
-- 湖畔林语后勤管理平台 · 种子数据（与前端 Mock 数据对齐；日期相对 NOW() 动态生成）
-- 演示账号：admin / hqadmin / worker1 / worker2 / worker3 / owner1~owner4，密码均 123456
-- （密码列存 MD5 摘要：MD5('123456') = e10adc3949ba59abbe56e057f20f883e）
-- ============================================================
USE hupan_linyu;
SET NAMES utf8mb4;

-- 清空既有数据（保证脚本可重复执行；无外键约束，直接 TRUNCATE 并重置自增）
TRUNCATE TABLE evaluation;
TRUNCATE TABLE repair_archive;
TRUNCATE TABLE stock_flow;
TRUNCATE TABLE repair_order;
TRUNCATE TABLE schedule;
TRUNCATE TABLE notice;
TRUNCATE TABLE urgent_level;
TRUNCATE TABLE warehouse_item;
TRUNCATE TABLE owner;
TRUNCATE TABLE worker;
TRUNCATE TABLE sys_user;
TRUNCATE TABLE message;
TRUNCATE TABLE upload_file;
TRUNCATE TABLE evaluation_appeal;
TRUNCATE TABLE follow_up_record;
TRUNCATE TABLE fault_template;
TRUNCATE TABLE sys_dict;
TRUNCATE TABLE community;

-- ---------- 账号 ----------
INSERT INTO sys_user (id, username, password, name, phone, role, enabled) VALUES
  (1, 'admin',   'e10adc3949ba59abbe56e057f20f883e', '系统管理员', '13800000001', 'sysadmin',  1),
  (2, 'hqadmin', 'e10adc3949ba59abbe56e057f20f883e', '王芳',       '13800000002', 'logistics', 1),
  (3, 'worker1', 'e10adc3949ba59abbe56e057f20f883e', '张建国',     '13800000003', 'worker',    1),
  (4, 'worker2', 'e10adc3949ba59abbe56e057f20f883e', '刘强',       '13800000004', 'worker',    1),
  (5, 'worker3', 'e10adc3949ba59abbe56e057f20f883e', '陈刚',       '13800000005', 'worker',    1),
  (6, 'owner1',  'e10adc3949ba59abbe56e057f20f883e', '李明',       '13800000006', 'owner',     1),
  (7, 'owner2',  'e10adc3949ba59abbe56e057f20f883e', '刘洋',       '13800000007', 'owner',     1),
  (8, 'owner3',  'e10adc3949ba59abbe56e057f20f883e', '陈静',       '13800000008', 'owner',     1),
  (9, 'owner4',  'e10adc3949ba59abbe56e057f20f883e', '赵磊',       '13800000009', 'owner',     1);

-- ---------- 维修人员档案 ----------
INSERT INTO worker (id, user_id, name, trade, phone, skill_level) VALUES
  (1, 3, '张建国', '水电维修', '13800000003', '高级工'),
  (2, 4, '刘强',   '家电维修', '13800000004', '中级工'),
  (3, 5, '陈刚',   '木工/门窗', '13800000005', '中级工');

-- ---------- 业主档案 ----------
INSERT INTO owner (id, user_id, name, building, room, phone) VALUES
  (1, 6, '李明', 'B2', '2栋3单元1202', '13800000006'),
  (2, 7, '刘洋', 'B1', '1栋2单元0805', '13800000007'),
  (3, 8, '陈静', 'B4', '4栋1单元1503', '13800000008'),
  (4, 9, '赵磊', 'B3', '3栋2单元0601', '13800000009');

-- ---------- 报修工单（覆盖三态与 0/1/2 紧急度；log 为操作日志 JSON） ----------
INSERT INTO repair_order (id, order_no, owner_id, owner_name, building, room, fault_type, description, photos, priority, status, draft, assigned_worker_id, assigned_worker_name, accepted_at, dispatched_at, started_at, finished_at, archive_id, log, created_at) VALUES
  (1, 'WO202611001', 1, '李明', 'B2', '2栋3单元1202', '水管漏水', '厨房下水管接口处渗水，地面有积水，希望尽快处理。', '[]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-11-23 08:12:00","action":"提交报修","by":"李明","note":"系统自动记录"}]', NOW() - INTERVAL 1 DAY),
  (2, 'WO202611002', 2, '刘洋', 'B1', '1栋2单元0805', '电梯故障', '电梯运行时有异响，偶尔停层不准，存在安全隐患。', '[]', 2, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-11-23 09:40:00","action":"提交报修","by":"刘洋","note":"系统检测为突发情况（电梯困人风险），已按特急处理"}]', NOW() - INTERVAL 1 DAY),
  (3, 'WO202611003', 3, '陈静', 'B4', '4栋1单元1503', '电路故障', '客厅插座无电，初步判断线路问题，晚上无法使用空调。', '[]', 0, 1, 0, 1, '张建国', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 1 DAY, NULL, NULL,
   '[{"time":"2026-11-22 15:20:00","action":"提交报修","by":"陈静"},{"time":"2026-11-22 16:05:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-11-22 16:30:00","action":"派单","by":"王芳","note":"指派维修人员：张建国"},{"time":"2026-11-23 09:00:00","action":"开始处理","by":"张建国","note":"上门维修"}]',
   NOW() - INTERVAL 2 DAY),
  (4, 'WO202611004', 4, '赵磊', 'B3', '3栋2单元0601', '门锁门窗', '入户门锁芯老化，开关门困难，需要更换。', '[]', 1, 1, 0, 3, '陈刚', NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, NULL, NULL, NULL,
   '[{"time":"2026-11-23 10:00:00","action":"提交报修","by":"赵磊"},{"time":"2026-11-23 10:30:00","action":"接单","by":"王芳"},{"time":"2026-11-23 11:00:00","action":"派单","by":"王芳","note":"指派维修人员：陈刚"}]',
   NOW() - INTERVAL 1 DAY),
  (5, 'WO202611005', 1, '李明', 'B2', '2栋3单元1202', '照明灯具', '楼道感应灯不亮，夜间出行不便。', '[]', 0, 2, 0, 2, '刘强', NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY, 1,
   '[{"time":"2026-11-18 09:00:00","action":"提交报修","by":"李明"},{"time":"2026-11-18 09:40:00","action":"接单","by":"王芳"},{"time":"2026-11-18 10:00:00","action":"派单","by":"王芳","note":"指派维修人员：刘强"},{"time":"2026-11-18 10:30:00","action":"开始处理","by":"刘强"},{"time":"2026-11-18 11:20:00","action":"完成维修","by":"刘强","note":"维修结果已归档"}]',
   NOW() - INTERVAL 6 DAY),
  (6, 'WO202611006', 2, '刘洋', 'B1', '1栋2单元0805', '水管漏水', '卫生间花洒软管漏水，需更换软管。', '[]', 0, 2, 0, 1, '张建国', NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY, 2,
   '[{"time":"2026-11-19 14:00:00","action":"提交报修","by":"刘洋"},{"time":"2026-11-19 14:30:00","action":"接单","by":"王芳"},{"time":"2026-11-19 15:00:00","action":"派单","by":"王芳","note":"指派维修人员：张建国"},{"time":"2026-11-19 15:40:00","action":"开始处理","by":"张建国"},{"time":"2026-11-19 16:50:00","action":"完成维修","by":"张建国","note":"维修结果已归档"}]',
   NOW() - INTERVAL 5 DAY),
  (7, 'WO202611007', 3, '陈静', 'B4', '4栋1单元1503', '燃气问题', '灶台点火困难，怀疑燃气软管老化。', '[]', 1, 2, 0, 2, '刘强', NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY, 3,
   '[{"time":"2026-11-20 09:10:00","action":"提交报修","by":"陈静"},{"time":"2026-11-20 09:50:00","action":"接单","by":"王芳"},{"time":"2026-11-20 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：刘强"},{"time":"2026-11-20 10:50:00","action":"开始处理","by":"刘强"},{"time":"2026-11-20 12:00:00","action":"完成维修","by":"刘强","note":"维修结果已归档"}]',
   NOW() - INTERVAL 4 DAY),
  (8, 'WO202611008', 4, '赵磊', 'B3', '3栋2单元0601', '公共设施', '地下车库排水渠盖板破损，车辆经过有异响。', '[]', 0, 2, 0, 3, '陈刚', NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY, 4,
   '[{"time":"2026-11-21 09:30:00","action":"提交报修","by":"赵磊"},{"time":"2026-11-21 10:00:00","action":"接单","by":"王芳"},{"time":"2026-11-21 10:30:00","action":"派单","by":"王芳","note":"指派维修人员：陈刚"},{"time":"2026-11-21 11:00:00","action":"开始处理","by":"陈刚"},{"time":"2026-11-21 14:00:00","action":"完成维修","by":"陈刚","note":"维修结果已归档"}]',
   NOW() - INTERVAL 3 DAY),
  (9, 'WO202611009', 1, '李明', 'B2', '2栋3单元1202', '电路故障', '卫生间插座短路跳闸（草稿示例，尚未提交）。', '[]', 0, 0, 1, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-11-24 10:30:00","action":"保存草稿","by":"李明","note":"尚未提交"}]', NOW());

-- ---------- 维修留档 ----------
INSERT INTO repair_archive (id, order_id, order_no, worker_id, worker_name, content, materials, repair_time) VALUES
  (1, 5, 'WO202611005', 2, '刘强', '更换楼道感应灯 4 盏，测试正常。', '[{"itemId":5,"name":"LED 感应灯","qty":4}]', NOW() - INTERVAL 6 DAY),
  (2, 6, 'WO202611006', 1, '张建国', '更换花洒软管（规格 1.5m），接头密封处理，压力测试正常。', '[{"itemId":1,"name":"进水软管","qty":1}]', NOW() - INTERVAL 5 DAY),
  (3, 7, 'WO202611007', 2, '刘强', '更换燃气软管并加装卡箍，点火测试正常，已提醒业主定期检查。', '[{"itemId":2,"name":"燃气软管","qty":1},{"itemId":9,"name":"卡箍","qty":2}]', NOW() - INTERVAL 4 DAY),
  (4, 8, 'WO202611008', 3, '陈刚', '更换破损盖板（600×400 球墨铸铁），加固边缘，通行正常。', '[{"itemId":10,"name":"盖板 600×400","qty":1}]', NOW() - INTERVAL 3 DAY);

-- ---------- 业主评价（含低分回访样例） ----------
INSERT INTO evaluation (id, order_id, order_no, owner_name, score, content, time, follow_up, follow_up_note) VALUES
  (1, 5, 'WO202611005', '李明', 5, '维修及时，服务态度好，灯更换后很亮。', NOW() - INTERVAL 5 DAY, 0, ''),
  (2, 6, 'WO202611006', '刘洋', 4, '水压正常了，就是等待时间稍长。', NOW() - INTERVAL 4 DAY, 0, ''),
  (3, 7, 'WO202611007', '陈静', 2, '上门时间比预约晚了半小时，工具准备不全。', NOW() - INTERVAL 3 DAY, 1, '低分评价已自动触发回访整改流程，请后勤管理员跟进'),
  (4, 8, 'WO202611008', '赵磊', 5, '很专业，盖板换完没有噪音了。', NOW() - INTERVAL 2 DAY, 0, '');

-- ---------- 仓库物资（含低于预警阈值样例） ----------
INSERT INTO warehouse_item (id, code, name, category, spec, unit, stock, threshold, price) VALUES
  (1,  'WT-001', '进水软管',     '管材管件', 'Φ20×1.5m',        '根', 26, 10, 15),
  (2,  'WT-002', '燃气软管',     '管材管件', 'Φ9.5×1.2m',       '根', 8,  10, 22),
  (3,  'WT-003', '铜芯电线 2.5mm²', '电工器材', 'BV 2.5mm² 100m/卷', '卷', 14, 5,  118),
  (4,  'WT-004', '空气开关 32A', '电工器材', 'DZ47-63 1P',      '个', 30, 8,  28),
  (5,  'WT-005', 'LED 感应灯',   '照明灯具', '9W 声光控',        '盏', 12, 6,  35),
  (6,  'WT-006', '球阀 DN20',    '管材管件', '全铜',            '个', 40, 10, 18),
  (7,  'WT-007', '玻璃胶',       '五金辅料', '300ml/支',        '支', 22, 8,  12),
  (8,  'WT-008', '膨胀螺丝',     '五金辅料', 'M8×60',           '盒', 18, 5,  16),
  (9,  'WT-009', '卡箍',         '五金辅料', 'Φ13-19',          '个', 100, 20, 1.5),
  (10, 'WT-010', '盖板 600×400', '公共设施', '球墨铸铁',        '块', 4,  5,  260),
  (11, 'WT-011', '门锁芯',       '五金辅料', 'C 级防盗',        '套', 9,  4,  66),
  (12, 'WT-012', 'LED 灯泡 12W', '照明灯具', 'E27 白光',       '只', 60, 20, 9);

-- ---------- 出入库流水 ----------
INSERT INTO stock_flow (id, item_id, item_name, type, qty, operator_name, related_order_no, note, time) VALUES
  (1, 1,  '进水软管',     'in',    20,  '王芳', '',            '季度采购入库', NOW() - INTERVAL 8 DAY),
  (2, 1,  '进水软管',     'out',   -1,  '张建国', 'WO202611006', '工单领用',     NOW() - INTERVAL 5 DAY),
  (3, 2,  '燃气软管',     'out',   -1,  '刘强',   'WO202611007', '工单领用',     NOW() - INTERVAL 4 DAY),
  (4, 5,  'LED 感应灯',   'out',   -4,  '刘强',   'WO202611005', '工单领用',     NOW() - INTERVAL 6 DAY),
  (5, 10, '盖板 600×400', 'out',   -1,  '陈刚',   'WO202611008', '工单领用',     NOW() - INTERVAL 3 DAY),
  (6, 3,  '铜芯电线 2.5mm²', 'in',  10,  '王芳',  '',            '采购入库',     NOW() - INTERVAL 7 DAY),
  (7, 12, 'LED 灯泡 12W', 'check', -2,  '王芳',   '',            '月盘点盘亏调整', NOW() - INTERVAL 2 DAY);

-- ---------- 排班（未来 8 天 × 3 班；含调班/加派标记样例） ----------
INSERT INTO schedule (id, worker_id, worker_name, date, shift, phone, note, adjusted) VALUES
  (1,  1, '张建国', DATE_ADD(CURDATE(), INTERVAL 0 DAY),  'MORNING', '13800000003', '', 0),
  (2,  2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 0 DAY),  'EVENING', '13800000004', '', 0),
  (3,  3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 0 DAY),  'NIGHT',   '13800000005', '', 0),
  (4,  2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 1 DAY),  'MORNING', '13800000004', '', 1),
  (5,  3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 1 DAY),  'EVENING', '13800000005', '', 0),
  (6,  1, '张建国', DATE_ADD(CURDATE(), INTERVAL 1 DAY),  'NIGHT',   '13800000003', '', 0),
  (7,  3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 2 DAY),  'MORNING', '13800000005', '', 0),
  (8,  1, '张建国', DATE_ADD(CURDATE(), INTERVAL 2 DAY),  'EVENING', '13800000003', '', 0),
  (9,  2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 2 DAY),  'NIGHT',   '13800000004', '', 0),
  (10, 1, '张建国', DATE_ADD(CURDATE(), INTERVAL 3 DAY),  'MORNING', '13800000003', '', 0),
  (11, 2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 3 DAY),  'EVENING', '13800000004', '', 0),
  (12, 3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 3 DAY),  'NIGHT',   '13800000005', '', 0),
  (13, 2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 4 DAY),  'MORNING', '13800000004', '', 0),
  (14, 3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 4 DAY),  'EVENING', '13800000005', '', 0),
  (15, 1, '张建国', DATE_ADD(CURDATE(), INTERVAL 4 DAY),  'NIGHT',   '13800000003', '', 0),
  (16, 3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 5 DAY),  'MORNING', '13800000005', '临时加派', 1),
  (17, 1, '张建国', DATE_ADD(CURDATE(), INTERVAL 5 DAY),  'EVENING', '13800000003', '', 0),
  (18, 2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 5 DAY),  'NIGHT',   '13800000004', '', 0),
  (19, 1, '张建国', DATE_ADD(CURDATE(), INTERVAL 6 DAY),  'MORNING', '13800000003', '', 0),
  (20, 2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 6 DAY),  'EVENING', '13800000004', '', 0),
  (21, 3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 6 DAY),  'NIGHT',   '13800000005', '', 0),
  (22, 2, '刘强',   DATE_ADD(CURDATE(), INTERVAL 7 DAY),  'MORNING', '13800000004', '', 0),
  (23, 3, '陈刚',   DATE_ADD(CURDATE(), INTERVAL 7 DAY),  'EVENING', '13800000005', '', 0),
  (24, 1, '张建国', DATE_ADD(CURDATE(), INTERVAL 7 DAY),  'NIGHT',   '13800000003', '', 0);

-- ---------- 公告 ----------
INSERT INTO notice (id, title, content, top, time) VALUES
  (1, '关于小区消防年检停水测试的通知', '本周六 14:00-16:00 将进行消防管道测试，期间 3 号楼下水区可能水压偏低，请业主提前储水备用。', 1, NOW() - INTERVAL 2 DAY),
  (2, '电梯年度检修计划发布', '1 号楼电梯将于本月 20 日-22 日轮流检修，每部停运约半天，请合理安排出行。', 0, NOW() - INTERVAL 5 DAY),
  (3, '业主报修服务升级公告', '线上报修系统已上线，支持故障照片上传与进度实时查询；突发情况（水管爆裂/电梯困人等）请优先拨打应急热线。', 0, NOW() - INTERVAL 10 DAY);

-- ---------- 突发情况优先级等级 ----------
INSERT INTO urgent_level (id, level_key, label, color, response_hours, description, enabled) VALUES
  (1, 'URGENT',    '特急', '#e02020', 1,  '水管爆裂、电梯困人、漏电等危及人身/财产安全的突发情况', 1),
  (2, 'EMERGENCY', '紧急', '#f56c6c', 4,  '影响正常生活秩序的故障（停水停电、大面积漏水等）', 1),
  (3, 'NORMAL',    '一般', '#64748b', 24, '一般性维修需求，按正常排班处理', 1);

-- 自增序列校正（避免后续插入主键冲突）
ALTER TABLE sys_user AUTO_INCREMENT = 100;
ALTER TABLE repair_order AUTO_INCREMENT = 100;
ALTER TABLE repair_archive AUTO_INCREMENT = 100;
ALTER TABLE evaluation AUTO_INCREMENT = 100;
ALTER TABLE warehouse_item AUTO_INCREMENT = 100;
ALTER TABLE stock_flow AUTO_INCREMENT = 100;
ALTER TABLE schedule AUTO_INCREMENT = 100;
ALTER TABLE notice AUTO_INCREMENT = 100;
ALTER TABLE urgent_level AUTO_INCREMENT = 100;
-- ============================================================
-- v2 种子数据：小区 / 字典 / 报修模板 / 演示消息
-- ============================================================
INSERT INTO community (id, code, name, address) VALUES
  (1, 'HPHY',   '湖畔林语小区', '九江市濂溪区湖畔路 18 号'),
  (2, 'HPHY-2', '湖畔林语二期', '九江市濂溪区湖畔路 88 号');

-- 系统管理员跨小区
UPDATE sys_user SET community_id = 0 WHERE role = 'sysadmin';

-- 字典：故障类型
INSERT INTO sys_dict (dict_type, dict_key, dict_value, sort_no) VALUES
  ('fault_type', 'water',    '水管漏水', 1),
  ('fault_type', 'electric', '电路故障', 2),
  ('fault_type', 'elevator', '电梯故障', 3),
  ('fault_type', 'door',     '门锁门窗', 4),
  ('fault_type', 'gas',      '燃气问题', 5),
  ('fault_type', 'light',    '照明灯具', 6),
  ('fault_type', 'public',   '公共设施', 7),
  ('fault_type', 'other',    '其他',     8);

-- 字典：楼栋
INSERT INTO sys_dict (dict_type, dict_key, dict_value, sort_no) VALUES
  ('building', 'B1', '1号楼', 1),
  ('building', 'B2', '2号楼', 2),
  ('building', 'B3', '3号楼', 3),
  ('building', 'B4', '4号楼', 4),
  ('building', 'B5', '5号楼', 5),
  ('building', 'B6', '6号楼', 6);

-- 报修模板（常见故障知识库）：业主选择类型后自动带出描述
INSERT INTO fault_template (fault_type, title, content, sort_no) VALUES
  ('水管漏水', '厨房下水管渗水', '厨房下水管接口处持续渗水，地面有积水，已用盆临时接水，请尽快上门处理。', 1),
  ('水管漏水', '卫生间花洒漏水', '卫生间花洒软管接头漏水，水量较大，需要更换软管。', 2),
  ('水管漏水', '入户总阀漏水', '入户总水阀关闭后仍有渗漏，怀疑阀门老化，需要更换。', 3),
  ('电路故障', '插座无电', '客厅/卧室插座无电，其他房间正常，疑似线路或空开问题。', 1),
  ('电路故障', '频繁跳闸', '使用大功率电器时频繁跳闸，影响正常生活，需要排查线路。', 2),
  ('电梯故障', '电梯异响/停层不准', '电梯运行时有异响，偶尔停层不准，存在安全隐患，请尽快检修。', 1),
  ('门锁门窗', '门锁芯老化', '入户门锁芯老化，开关门困难，需要更换锁芯。', 1),
  ('燃气问题', '灶台点火困难', '灶台点火困难，怀疑燃气软管老化，请安排专业人员检查。', 1),
  ('照明灯具', '楼道感应灯不亮', '楼道感应灯不亮，夜间出行不便，需要更换灯具。', 1),
  ('公共设施', '地库盖板破损', '地下车库排水渠盖板破损，车辆经过有异响，存在安全隐患。', 1),
  ('其他', '其他问题', '请补充故障现象、发生时间与影响范围。', 1);

-- 演示消息（登录后顶栏铃铛有内容）
INSERT INTO message (community_id, recipient_id, recipient_role, type, title, content, biz_type, biz_id, read_flag) VALUES
  (1, 2, 'logistics', 'system',     '欢迎使用', '系统已升级至 v2，新增消息中心、草稿编辑、工单取消、附件上传等功能。', '', NULL, 1),
  (1, 2, 'logistics', 'evaluation', '低分评价待回访', '有一条 2 星评价已自动进入待回访整改。', 'evaluation', 3, 0),
  (1, 2, 'logistics', 'overdue',    '紧急工单已超时', '工单 WO202611002（电梯故障）已超过响应时限，请尽快派单。', 'order', 2, 0),
  (1, 3, 'worker',    'dispatch',   '您有新的派单', '工单 WO202611004 已指派给您，请及时上门。', 'order', 4, 0),
  (1, 3, 'worker',    'overdue',    '紧急工单提醒', '工单 WO202611002（电梯故障）已超过响应时限，请优先处理。', 'order', 2, 0),
  (1, 6, 'owner',     'complete',   '您的报修已完工', '工单 WO202611005 已维修完成，可查看留档并评价。', 'order', 5, 0);

-- v2 新表自增起点
ALTER TABLE message AUTO_INCREMENT = 1000;
ALTER TABLE upload_file AUTO_INCREMENT = 1000;
ALTER TABLE evaluation_appeal AUTO_INCREMENT = 1000;
ALTER TABLE follow_up_record AUTO_INCREMENT = 1000;
ALTER TABLE fault_template AUTO_INCREMENT = 1000;
ALTER TABLE sys_dict AUTO_INCREMENT = 1000;
-- ============================================================
-- v3 扩充数据：接线员角色 / 更多维修人员 / 更多业主与楼栋 / 更多工单
-- 说明：账号密码统一 123456（MD5 摘要）
-- ============================================================

-- 接线员（客服坐席）
INSERT INTO sys_user (id, username, password, name, phone, role, enabled, community_id) VALUES
  (10, 'callcenter', 'e10adc3949ba59abbe56e057f20f883e', '小林（接线员）', '13800000010', 'dispatcher', 1, 1);

-- 新增维修人员账号（worker4~worker8）
INSERT INTO sys_user (id, username, password, name, phone, role, enabled, community_id) VALUES
  (11, 'worker4', 'e10adc3949ba59abbe56e057f20f883e', '王海', '13800000011', 'worker', 1, 1),
  (12, 'worker5', 'e10adc3949ba59abbe56e057f20f883e', '李娜', '13800000012', 'worker', 1, 1),
  (13, 'worker6', 'e10adc3949ba59abbe56e057f20f883e', '赵鹏', '13800000013', 'worker', 1, 1),
  (14, 'worker7', 'e10adc3949ba59abbe56e057f20f883e', '孙涛', '13800000014', 'worker', 1, 1),
  (15, 'worker8', 'e10adc3949ba59abbe56e057f20f883e', '周敏', '13800000015', 'worker', 1, 1);

INSERT INTO worker (id, user_id, name, trade, phone, skill_level, community_id) VALUES
  (4, 11, '王海', '水电维修', '13800000011', '中级工', 1),
  (5, 12, '李娜', '家电维修', '13800000012', '高级工', 1),
  (6, 13, '赵鹏', '电梯/机电', '13800000013', '高级工', 1),
  (7, 14, '孙涛', '木工/门窗', '13800000014', '中级工', 1),
  (8, 15, '周敏', '综合维修', '13800000015', '初级工', 1);

-- 新增业主账号（owner5~owner12）
INSERT INTO sys_user (id, username, password, name, phone, role, enabled, community_id) VALUES
  (16, 'owner5',  'e10adc3949ba59abbe56e057f20f883e', '孙丽', '13800000016', 'owner', 1, 1),
  (17, 'owner6',  'e10adc3949ba59abbe56e057f20f883e', '周杰', '13800000017', 'owner', 1, 1),
  (18, 'owner7',  'e10adc3949ba59abbe56e057f20f883e', '吴敏', '13800000018', 'owner', 1, 1),
  (19, 'owner8',  'e10adc3949ba59abbe56e057f20f883e', '郑强', '13800000019', 'owner', 1, 1),
  (20, 'owner9',  'e10adc3949ba59abbe56e057f20f883e', '王芳', '13800000020', 'owner', 1, 1),
  (21, 'owner10', 'e10adc3949ba59abbe56e057f20f883e', '冯磊', '13800000021', 'owner', 1, 1),
  (22, 'owner11', 'e10adc3949ba59abbe56e057f20f883e', '许静', '13800000022', 'owner', 1, 1),
  (23, 'owner12', 'e10adc3949ba59abbe56e057f20f883e', '何军', '13800000023', 'owner', 1, 1);

INSERT INTO owner (id, user_id, name, building, room, phone, community_id) VALUES
  (5,  16, '孙丽', 'B5', '5栋1单元0902', '13800000016', 1),
  (6,  17, '周杰', 'B6', '6栋2单元1201', '13800000017', 1),
  (7,  18, '吴敏', 'B7', '7栋1单元0803', '13800000018', 1),
  (8,  19, '郑强', 'B8', '8栋2单元1601', '13800000019', 1),
  (9,  20, '王芳', 'B1', '1栋3单元0502', '13800000020', 1),
  (10, 21, '冯磊', 'B2', '2栋1单元1803', '13800000021', 1),
  (11, 22, '许静', 'B3', '3栋4单元0702', '13800000022', 1),
  (12, 23, '何军', 'B4', '4栋2单元2101', '13800000023', 1);

-- 新增楼栋字典
INSERT INTO sys_dict (dict_type, dict_key, dict_value, sort_no) VALUES
  ('building', 'B7', '7号楼', 7),
  ('building', 'B8', '8号楼', 8);

-- 新增工单：覆盖新楼栋/新业主，含待处理（供自动派单演示）与处理中
INSERT INTO repair_order (id, order_no, owner_id, owner_name, building, room, fault_type, description, photos, priority, status, draft, assigned_worker_id, assigned_worker_name, accepted_at, dispatched_at, started_at, finished_at, archive_id, log, created_at, community_id) VALUES
  (10, 'WO202611010', 5,  '孙丽', 'B5', '5栋1单元0902', '照明灯具', '客厅吸顶灯闪烁，疑似镇流器故障，需要检修更换。', '[]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-12 09:10:00","action":"提交报修","by":"孙丽","note":"业主线上提交"}]', NOW() - INTERVAL 2 DAY, 1),
  (11, 'WO202611011', 6,  '周杰', 'B6', '6栋2单元1201', '水管漏水', '阳台洗衣机进水管接口渗水，地面湿滑。', '[]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-13 10:20:00","action":"提交报修","by":"周杰","note":"业主线上提交"}]', NOW() - INTERVAL 1 DAY, 1),
  (12, 'WO202611012', 7,  '吴敏', 'B7', '7栋1单元0803', '电梯故障', '7号楼东梯运行异响，且关门缓慢。', '[]', 2, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-13 08:05:00","action":"提交报修","by":"吴敏","note":"突发情况：电梯安全风险"}]', NOW() - INTERVAL 1 DAY, 1),
  (13, 'WO202611013', 8,  '郑强', 'B8', '8栋2单元1601', '电路故障', '厨房插座跳闸，空开推不上去。', '[]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-14 19:30:00","action":"提交报修","by":"郑强"}]', NOW() - INTERVAL 6 HOUR, 1),
  (14, 'WO202611014', 9,  '王芳', 'B1', '1栋3单元0502', '门锁门窗', '卧室窗户把手松动，关不严，雨天渗水。', '[]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-14 14:00:00","action":"接线员代报","by":"小林（接线员）","note":"来源：业主电话报修"}]', NOW() - INTERVAL 20 HOUR, 1),
  (15, 'WO202611015', 10, '冯磊', 'B2', '2栋1单元1803', '燃气问题', '燃气灶打不着火，怀疑电池或点火针故障。', '[]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-14 11:15:00","action":"提交报修","by":"冯磊"}]', NOW() - INTERVAL 22 HOUR, 1),
  (16, 'WO202611016', 11, '许静', 'B3', '3栋4单元0702', '公共设施', '单元门禁读卡器失灵，刷卡没反应。', '[]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-13 16:40:00","action":"提交报修","by":"许静"}]', NOW() - INTERVAL 2 DAY, 1),
  (17, 'WO202611017', 12, '何军', 'B4', '4栋2单元2101', '其他', '空调外机支架锈蚀，担心存在安全隐患。', '[]', 2, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL,
   '[{"time":"2026-12-14 09:00:00","action":"提交报修","by":"何军","note":"高空坠物风险，按特急处理"}]', NOW() - INTERVAL 10 HOUR, 1),
  (18, 'WO202611018', 5,  '孙丽', 'B5', '5栋1单元0902', '水管漏水', '卫生间马桶进水阀漏水，需要更换。', '[]', 0, 1, 0, 4, '王海', NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 3 HOUR, NULL, NULL,
   '[{"time":"2026-12-13 15:00:00","action":"提交报修","by":"孙丽"},{"time":"2026-12-13 15:20:00","action":"接单","by":"王芳"},{"time":"2026-12-13 15:30:00","action":"派单","by":"王芳","note":"指派维修人员：王海"},{"time":"2026-12-14 08:30:00","action":"开始处理","by":"王海"}]', NOW() - INTERVAL 1 DAY, 1),
  (19, 'WO202611019', 6,  '周杰', 'B6', '6栋2单元1201', '照明灯具', '地下车库照明灯管损坏 3 根，光线昏暗。', '[]', 0, 1, 0, 5, '李娜', NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 1 DAY, NULL, NULL,
   '[{"time":"2026-12-12 10:00:00","action":"提交报修","by":"周杰"},{"time":"2026-12-12 10:30:00","action":"接单","by":"王芳"},{"time":"2026-12-12 11:00:00","action":"派单","by":"王芳","note":"指派维修人员：李娜"},{"time":"2026-12-13 09:00:00","action":"开始处理","by":"李娜"}]', NOW() - INTERVAL 2 DAY, 1),
  (20, 'WO202611020', 7,  '吴敏', 'B7', '7栋1单元0803', '电路故障', '入户配电箱有焦糊味，已断电等待检修。', '[]', 2, 1, 0, 6, '赵鹏', NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 2 HOUR, NULL, NULL,
   '[{"time":"2026-12-14 11:00:00","action":"提交报修","by":"吴敏"},{"time":"2026-12-14 11:10:00","action":"接单","by":"王芳"},{"time":"2026-12-14 11:20:00","action":"派单","by":"王芳","note":"指派维修人员：赵鹏"},{"time":"2026-12-14 12:00:00","action":"开始处理","by":"赵鹏"}]', NOW() - INTERVAL 4 HOUR, 1),
  (21, 'WO202611021', 8,  '郑强', 'B8', '8栋2单元1601', '门锁门窗', '入户门合页异响，关门不严。', '[]', 0, 1, 0, 7, '孙涛', NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, NULL, NULL, NULL,
   '[{"time":"2026-12-13 09:00:00","action":"提交报修","by":"郑强"},{"time":"2026-12-13 09:30:00","action":"接单","by":"王芳"},{"time":"2026-12-13 10:00:00","action":"派单","by":"王芳","note":"指派维修人员：孙涛"}]', NOW() - INTERVAL 1 DAY, 1);

-- 新维修人员的排班（覆盖未来 3 天，供"当班优先"自动派单使用）
INSERT INTO schedule (worker_id, worker_name, date, shift, phone, note, adjusted, community_id) VALUES
  (4, '王海', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'MORNING', '13800000011', '', 0, 1),
  (5, '李娜', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'EVENING', '13800000012', '', 0, 1),
  (6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'NIGHT',   '13800000013', '', 0, 1),
  (7, '孙涛', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'MORNING', '13800000014', '', 0, 1),
  (8, '周敏', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'EVENING', '13800000015', '', 0, 1),
  (4, '王海', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'NIGHT',   '13800000011', '', 0, 1),
  (5, '李娜', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'MORNING', '13800000012', '', 0, 1),
  (6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'EVENING', '13800000013', '', 0, 1);

-- 自增起点上调（容纳扩充数据）
ALTER TABLE sys_user AUTO_INCREMENT = 200;
ALTER TABLE worker AUTO_INCREMENT = 200;
ALTER TABLE owner AUTO_INCREMENT = 200;
ALTER TABLE repair_order AUTO_INCREMENT = 200;

-- ===== v5 DATA START =====
-- ============================================================
-- v5 种子数据：35 栋 / 60 业主 / 12 维修人员 / 80 工单 / 新业务域
-- 由 tools/gen-v5-seed.mjs 生成，日期均相对 CURDATE()/NOW()
-- ============================================================
SET NAMES utf8mb4;

-- 清空 v5 业务表与待重建的排班
TRUNCATE TABLE staff_certificate;
TRUNCATE TABLE staff;
TRUNCATE TABLE inspection_record;
TRUNCATE TABLE inspection_plan;
TRUNCATE TABLE equipment;
TRUNCATE TABLE fire_check;
TRUNCATE TABLE fire_facility;
TRUNCATE TABLE elevator_check;
TRUNCATE TABLE maintenance_order;
TRUNCATE TABLE security_shift;
TRUNCATE TABLE patrol_record;
TRUNCATE TABLE patrol_point;
TRUNCATE TABLE visitor;
TRUNCATE TABLE security_event;
TRUNCATE TABLE greening_record;
TRUNCATE TABLE greening_task;
TRUNCATE TABLE greening_area;
TRUNCATE TABLE owner_member;
TRUNCATE TABLE owner_pet;
TRUNCATE TABLE owner_change_log;
TRUNCATE TABLE vehicle_access_log;
TRUNCATE TABLE vehicle;
TRUNCATE TABLE parking_space;
TRUNCATE TABLE schedule;

-- ---------- 楼栋字典扩充至 B1~B35 ----------
INSERT INTO sys_dict (dict_type, dict_key, dict_value, sort_no) VALUES
  ('building', 'B9', '9号楼', 9),
  ('building', 'B10', '10号楼', 10),
  ('building', 'B11', '11号楼', 11),
  ('building', 'B12', '12号楼', 12),
  ('building', 'B13', '13号楼', 13),
  ('building', 'B14', '14号楼', 14),
  ('building', 'B15', '15号楼', 15),
  ('building', 'B16', '16号楼', 16),
  ('building', 'B17', '17号楼', 17),
  ('building', 'B18', '18号楼', 18),
  ('building', 'B19', '19号楼', 19),
  ('building', 'B20', '20号楼', 20),
  ('building', 'B21', '21号楼', 21),
  ('building', 'B22', '22号楼', 22),
  ('building', 'B23', '23号楼', 23),
  ('building', 'B24', '24号楼', 24),
  ('building', 'B25', '25号楼', 25),
  ('building', 'B26', '26号楼', 26),
  ('building', 'B27', '27号楼', 27),
  ('building', 'B28', '28号楼', 28),
  ('building', 'B29', '29号楼', 29),
  ('building', 'B30', '30号楼', 30),
  ('building', 'B31', '31号楼', 31),
  ('building', 'B32', '32号楼', 32),
  ('building', 'B33', '33号楼', 33),
  ('building', 'B34', '34号楼', 34),
  ('building', 'B35', '35号楼', 35);

-- ---------- 新账号：维修9-12 / 保安 / 绿化 / 设备 / 业主13-60 ----------
INSERT INTO sys_user (id, username, password, name, phone, role, enabled, community_id) VALUES
  (24, 'worker9', 'e10adc3949ba59abbe56e057f20f883e', '马超', '13800000024', 'worker', 1, 1),
  (25, 'worker10', 'e10adc3949ba59abbe56e057f20f883e', '郭静', '13800000025', 'worker', 1, 1),
  (26, 'worker11', 'e10adc3949ba59abbe56e057f20f883e', '何勇', '13800000026', 'worker', 1, 1),
  (27, 'worker12', 'e10adc3949ba59abbe56e057f20f883e', '高敏', '13800000027', 'worker', 1, 1),
  (28, 'security1', 'e10adc3949ba59abbe56e057f20f883e', '赵铁柱', '13900001001', 'security', 1, 1),
  (29, 'security2', 'e10adc3949ba59abbe56e057f20f883e', '孙立', '13900001002', 'security', 1, 1),
  (30, 'security3', 'e10adc3949ba59abbe56e057f20f883e', '周保国', '13900001003', 'security', 1, 1),
  (31, 'gardener1', 'e10adc3949ba59abbe56e057f20f883e', '李园', '13900002001', 'greening', 1, 1),
  (32, 'gardener2', 'e10adc3949ba59abbe56e057f20f883e', '钱芳', '13900002002', 'greening', 1, 1),
  (33, 'equipment1', 'e10adc3949ba59abbe56e057f20f883e', '吴国庆', '13900003001', 'equipment', 1, 1),
  (34, 'equipment2', 'e10adc3949ba59abbe56e057f20f883e', '郑伟', '13900003002', 'equipment', 1, 1),
  (35, 'owner13', 'e10adc3949ba59abbe56e057f20f883e', '刘秀英', '13910000000', 'owner', 1, 1),
  (36, 'owner14', 'e10adc3949ba59abbe56e057f20f883e', '徐平', '13910000137', 'owner', 1, 1),
  (37, 'owner15', 'e10adc3949ba59abbe56e057f20f883e', '郭俊杰', '13910000274', 'owner', 1, 1),
  (38, 'owner16', 'e10adc3949ba59abbe56e057f20f883e', '韩静', '13910000411', 'owner', 1, 1),
  (39, 'owner17', 'e10adc3949ba59abbe56e057f20f883e', '曹霞', '13910000548', 'owner', 1, 1),
  (40, 'owner18', 'e10adc3949ba59abbe56e057f20f883e', '彭梓萱', '13910000685', 'owner', 1, 1),
  (41, 'owner19', 'e10adc3949ba59abbe56e057f20f883e', '杨敏', '13910000822', 'owner', 1, 1),
  (42, 'owner20', 'e10adc3949ba59abbe56e057f20f883e', '胡超', '13910000959', 'owner', 1, 1),
  (43, 'owner21', 'e10adc3949ba59abbe56e057f20f883e', '罗思远', '13910001096', 'owner', 1, 1),
  (44, 'owner22', 'e10adc3949ba59abbe56e057f20f883e', '冯娜', '13910001233', 'owner', 1, 1),
  (45, 'owner23', 'e10adc3949ba59abbe56e057f20f883e', '邓明', '13910001370', 'owner', 1, 1),
  (46, 'owner24', 'e10adc3949ba59abbe56e057f20f883e', '王雨欣', '13910001507', 'owner', 1, 1),
  (47, 'owner25', 'e10adc3949ba59abbe56e057f20f883e', '赵芳', '13910001644', 'owner', 1, 1),
  (48, 'owner26', 'e10adc3949ba59abbe56e057f20f883e', '高涛', '13910001781', 'owner', 1, 1),
  (49, 'owner27', 'e10adc3949ba59abbe56e057f20f883e', '宋浩然', '13910001918', 'owner', 1, 1),
  (50, 'owner28', 'e10adc3949ba59abbe56e057f20f883e', '董伟', '13910002055', 'owner', 1, 1),
  (51, 'owner29', 'e10adc3949ba59abbe56e057f20f883e', '傅艳', '13910002192', 'owner', 1, 1),
  (52, 'owner30', 'e10adc3949ba59abbe56e057f20f883e', '张子涵', '13910002329', 'owner', 1, 1),
  (53, 'owner31', 'e10adc3949ba59abbe56e057f20f883e', '吴嘉怡', '13910002466', 'owner', 1, 1),
  (54, 'owner32', 'e10adc3949ba59abbe56e057f20f883e', '何娟', '13910002603', 'owner', 1, 1),
  (55, 'owner33', 'e10adc3949ba59abbe56e057f20f883e', '谢飞', '13910002740', 'owner', 1, 1),
  (56, 'owner34', 'e10adc3949ba59abbe56e057f20f883e', '程晨曦', '13910002877', 'owner', 1, 1),
  (57, 'owner35', 'e10adc3949ba59abbe56e057f20f883e', '曾杰', '13910003014', 'owner', 1, 1),
  (58, 'owner36', 'e10adc3949ba59abbe56e057f20f883e', '陈玉兰', '13910003151', 'owner', 1, 1),
  (59, 'owner37', 'e10adc3949ba59abbe56e057f20f883e', '孙子墨', '13910003288', 'owner', 1, 1),
  (60, 'owner38', 'e10adc3949ba59abbe56e057f20f883e', '马军', '13910003425', 'owner', 1, 1),
  (61, 'owner39', 'e10adc3949ba59abbe56e057f20f883e', '唐红', '13910003562', 'owner', 1, 1),
  (62, 'owner40', 'e10adc3949ba59abbe56e057f20f883e', '袁佳琪', '13910003699', 'owner', 1, 1),
  (63, 'owner41', 'e10adc3949ba59abbe56e057f20f883e', '吕勇', '13910003836', 'owner', 1, 1),
  (64, 'owner42', 'e10adc3949ba59abbe56e057f20f883e', '黄华', '13910003973', 'owner', 1, 1),
  (65, 'owner43', 'e10adc3949ba59abbe56e057f20f883e', '朱宇轩', '13910004110', 'owner', 1, 1),
  (66, 'owner44', 'e10adc3949ba59abbe56e057f20f883e', '梁洋', '13910004247', 'owner', 1, 1),
  (67, 'owner45', 'e10adc3949ba59abbe56e057f20f883e', '于鹏', '13910004384', 'owner', 1, 1),
  (68, 'owner46', 'e10adc3949ba59abbe56e057f20f883e', '许诗涵', '13910004521', 'owner', 1, 1),
  (69, 'owner47', 'e10adc3949ba59abbe56e057f20f883e', '李磊', '13910004658', 'owner', 1, 1),
  (70, 'owner48', 'e10adc3949ba59abbe56e057f20f883e', '周桂英', '13910004795', 'owner', 1, 1),
  (71, 'owner49', 'e10adc3949ba59abbe56e057f20f883e', '林一鸣', '13910004932', 'owner', 1, 1),
  (72, 'owner50', 'e10adc3949ba59abbe56e057f20f883e', '郑强', '13910005069', 'owner', 1, 1),
  (73, 'owner51', 'e10adc3949ba59abbe56e057f20f883e', '萧刚', '13910005206', 'owner', 1, 1),
  (74, 'owner52', 'e10adc3949ba59abbe56e057f20f883e', '沈欣怡', '13910005343', 'owner', 1, 1),
  (75, 'owner53', 'e10adc3949ba59abbe56e057f20f883e', '刘秀英', '13910005480', 'owner', 1, 1),
  (76, 'owner54', 'e10adc3949ba59abbe56e057f20f883e', '徐平', '13910005617', 'owner', 1, 1),
  (77, 'owner55', 'e10adc3949ba59abbe56e057f20f883e', '郭俊杰', '13910005754', 'owner', 1, 1),
  (78, 'owner56', 'e10adc3949ba59abbe56e057f20f883e', '韩静', '13910005891', 'owner', 1, 1),
  (79, 'owner57', 'e10adc3949ba59abbe56e057f20f883e', '曹霞', '13910006028', 'owner', 1, 1),
  (80, 'owner58', 'e10adc3949ba59abbe56e057f20f883e', '彭梓萱', '13910006165', 'owner', 1, 1),
  (81, 'owner59', 'e10adc3949ba59abbe56e057f20f883e', '杨敏', '13910006302', 'owner', 1, 1),
  (82, 'owner60', 'e10adc3949ba59abbe56e057f20f883e', '胡超', '13910006439', 'owner', 1, 1);

-- ---------- 维修人员扩充至 12 人 + 档案字段 ----------
INSERT INTO worker (id, user_id, staff_no, name, trade, phone, skill_level, hire_date, id_last4, emergency_contact, status, community_id) VALUES
  (9, 24, 'W009', '马超', '消防/给排水', '13800000024', '高级工', DATE_SUB(CURDATE(), INTERVAL 787 DAY), '1639', '家属 139****2117', 1, 1),
  (10, 25, 'W010', '郭静', '弱电/监控', '13800000025', '中级工', DATE_SUB(CURDATE(), INTERVAL 830 DAY), '1710', '家属 139****2130', 1, 1),
  (11, 26, 'W011', '何勇', '综合维修', '13800000026', '中级工', DATE_SUB(CURDATE(), INTERVAL 873 DAY), '1781', '家属 139****2143', 1, 1),
  (12, 27, 'W012', '高敏', '水电维修', '13800000027', '中级工', DATE_SUB(CURDATE(), INTERVAL 916 DAY), '1852', '家属 139****2156', 1, 1);

UPDATE worker SET staff_no='W001', hire_date=DATE_SUB(CURDATE(), INTERVAL 421 DAY), id_last4='1083', emergency_contact='家属 139****3017', status=1 WHERE id=1;
UPDATE worker SET staff_no='W002', hire_date=DATE_SUB(CURDATE(), INTERVAL 462 DAY), id_last4='1166', emergency_contact='家属 139****3034', status=1 WHERE id=2;
UPDATE worker SET staff_no='W003', hire_date=DATE_SUB(CURDATE(), INTERVAL 503 DAY), id_last4='1249', emergency_contact='家属 139****3051', status=1 WHERE id=3;
UPDATE worker SET staff_no='W004', hire_date=DATE_SUB(CURDATE(), INTERVAL 544 DAY), id_last4='1332', emergency_contact='家属 139****3068', status=1 WHERE id=4;
UPDATE worker SET staff_no='W005', hire_date=DATE_SUB(CURDATE(), INTERVAL 585 DAY), id_last4='1415', emergency_contact='家属 139****3085', status=1 WHERE id=5;
UPDATE worker SET staff_no='W006', hire_date=DATE_SUB(CURDATE(), INTERVAL 626 DAY), id_last4='1498', emergency_contact='家属 139****3102', status=1 WHERE id=6;
UPDATE worker SET staff_no='W007', hire_date=DATE_SUB(CURDATE(), INTERVAL 667 DAY), id_last4='1581', emergency_contact='家属 139****3119', status=1 WHERE id=7;
UPDATE worker SET staff_no='W008', hire_date=DATE_SUB(CURDATE(), INTERVAL 708 DAY), id_last4='1664', emergency_contact='家属 139****3136', status=1 WHERE id=8;

-- ---------- 业主扩充至 60 户（覆盖 B1~B35） ----------
INSERT INTO owner (id, user_id, name, building, room, phone, area, house_type, id_card, move_in_date, status, emergency_contact, community_id) VALUES
  (13, 35, '刘秀英', 'B9', '9栋1单元0301', '13910000000', '89.5', '两室一厅', '360402********1481', DATE_SUB(CURDATE(), INTERVAL 99 DAY), 1, '刘先生/刘女士 139****0000', 1),
  (14, 36, '徐平', 'B10', '10栋2单元0802', '13910000137', '108.2', '三室两厅', '360402********1518', DATE_SUB(CURDATE(), INTERVAL 102 DAY), 1, '徐先生/徐女士 139****0137', 1),
  (15, 37, '郭俊杰', 'B11', '11栋3单元1303', '13910000274', '128.6', '四室两厅', '360402********1555', DATE_SUB(CURDATE(), INTERVAL 105 DAY), 1, '郭先生/郭女士 139****0274', 1),
  (16, 38, '韩静', 'B12', '12栋1单元1804', '13910000411', '96.4', '两室两厅', '360402********1592', DATE_SUB(CURDATE(), INTERVAL 108 DAY), 1, '韩先生/韩女士 139****0411', 1),
  (17, 39, '曹霞', 'B13', '13栋2单元0301', '13910000548', '142.8', '四室两厅', '360402********1629', DATE_SUB(CURDATE(), INTERVAL 111 DAY), 1, '曹先生/曹女士 139****0548', 1),
  (18, 40, '彭梓萱', 'B14', '14栋3单元0802', '13910000685', '89.5', '两室一厅', '360402********1666', DATE_SUB(CURDATE(), INTERVAL 114 DAY), 1, '彭先生/彭女士 139****0685', 1),
  (19, 41, '杨敏', 'B15', '15栋1单元1303', '13910000822', '108.2', '三室两厅', '360402********1703', DATE_SUB(CURDATE(), INTERVAL 117 DAY), 1, '杨先生/杨女士 139****0822', 1),
  (20, 42, '胡超', 'B16', '16栋2单元1804', '13910000959', '128.6', '四室两厅', '360402********1740', DATE_SUB(CURDATE(), INTERVAL 120 DAY), 1, '胡先生/胡女士 139****0959', 1),
  (21, 43, '罗思远', 'B17', '17栋3单元0301', '13910001096', '96.4', '两室两厅', '360402********1777', DATE_SUB(CURDATE(), INTERVAL 123 DAY), 1, '罗先生/罗女士 139****1096', 1),
  (22, 44, '冯娜', 'B18', '18栋1单元0802', '13910001233', '142.8', '四室两厅', '360402********1814', DATE_SUB(CURDATE(), INTERVAL 126 DAY), 1, '冯先生/冯女士 139****1233', 1),
  (23, 45, '邓明', 'B19', '19栋2单元1303', '13910001370', '89.5', '两室一厅', '360402********1851', DATE_SUB(CURDATE(), INTERVAL 129 DAY), 1, '邓先生/邓女士 139****1370', 1),
  (24, 46, '王雨欣', 'B20', '20栋3单元1804', '13910001507', '108.2', '三室两厅', '360402********1888', DATE_SUB(CURDATE(), INTERVAL 132 DAY), 1, '王先生/王女士 139****1507', 1),
  (25, 47, '赵芳', 'B21', '21栋1单元0301', '13910001644', '128.6', '四室两厅', '360402********1925', DATE_SUB(CURDATE(), INTERVAL 135 DAY), 1, '赵先生/赵女士 139****1644', 1),
  (26, 48, '高涛', 'B22', '22栋2单元0802', '13910001781', '96.4', '两室两厅', '360402********1962', DATE_SUB(CURDATE(), INTERVAL 138 DAY), 1, '高先生/高女士 139****1781', 1),
  (27, 49, '宋浩然', 'B23', '23栋3单元1303', '13910001918', '142.8', '四室两厅', '360402********1999', DATE_SUB(CURDATE(), INTERVAL 141 DAY), 1, '宋先生/宋女士 139****1918', 1),
  (28, 50, '董伟', 'B24', '24栋1单元1804', '13910002055', '89.5', '两室一厅', '360402********2036', DATE_SUB(CURDATE(), INTERVAL 144 DAY), 1, '董先生/董女士 139****2055', 1),
  (29, 51, '傅艳', 'B25', '25栋2单元0301', '13910002192', '108.2', '三室两厅', '360402********2073', DATE_SUB(CURDATE(), INTERVAL 147 DAY), 1, '傅先生/傅女士 139****2192', 1),
  (30, 52, '张子涵', 'B26', '26栋3单元0802', '13910002329', '128.6', '四室两厅', '360402********2110', DATE_SUB(CURDATE(), INTERVAL 150 DAY), 1, '张先生/张女士 139****2329', 1),
  (31, 53, '吴嘉怡', 'B27', '27栋1单元1303', '13910002466', '96.4', '两室两厅', '360402********2147', DATE_SUB(CURDATE(), INTERVAL 153 DAY), 1, '吴先生/吴女士 139****2466', 1),
  (32, 54, '何娟', 'B28', '28栋2单元1804', '13910002603', '142.8', '四室两厅', '360402********2184', DATE_SUB(CURDATE(), INTERVAL 156 DAY), 1, '何先生/何女士 139****2603', 1),
  (33, 55, '谢飞', 'B29', '29栋3单元0301', '13910002740', '89.5', '两室一厅', '360402********2221', DATE_SUB(CURDATE(), INTERVAL 159 DAY), 1, '谢先生/谢女士 139****2740', 1),
  (34, 56, '程晨曦', 'B30', '30栋1单元0802', '13910002877', '108.2', '三室两厅', '360402********2258', DATE_SUB(CURDATE(), INTERVAL 162 DAY), 1, '程先生/程女士 139****2877', 1),
  (35, 57, '曾杰', 'B31', '31栋2单元1303', '13910003014', '128.6', '四室两厅', '360402********2295', DATE_SUB(CURDATE(), INTERVAL 165 DAY), 1, '曾先生/曾女士 139****3014', 1),
  (36, 58, '陈玉兰', 'B32', '32栋3单元1804', '13910003151', '96.4', '两室两厅', '360402********2332', DATE_SUB(CURDATE(), INTERVAL 168 DAY), 1, '陈先生/陈女士 139****3151', 1),
  (37, 59, '孙子墨', 'B33', '33栋1单元0301', '13910003288', '142.8', '四室两厅', '360402********2369', DATE_SUB(CURDATE(), INTERVAL 171 DAY), 1, '孙先生/孙女士 139****3288', 1),
  (38, 60, '马军', 'B34', '34栋2单元0802', '13910003425', '89.5', '两室一厅', '360402********2406', DATE_SUB(CURDATE(), INTERVAL 174 DAY), 1, '马先生/马女士 139****3425', 1),
  (39, 61, '唐红', 'B35', '35栋3单元1303', '13910003562', '108.2', '三室两厅', '360402********2443', DATE_SUB(CURDATE(), INTERVAL 177 DAY), 1, '唐先生/唐女士 139****3562', 1),
  (40, 62, '袁佳琪', 'B1', '1栋1单元1804', '13910003699', '128.6', '四室两厅', '360402********2480', DATE_SUB(CURDATE(), INTERVAL 180 DAY), 1, '袁先生/袁女士 139****3699', 1),
  (41, 63, '吕勇', 'B2', '2栋2单元0301', '13910003836', '96.4', '两室两厅', '360402********2517', DATE_SUB(CURDATE(), INTERVAL 183 DAY), 1, '吕先生/吕女士 139****3836', 1),
  (42, 64, '黄华', 'B3', '3栋3单元0802', '13910003973', '142.8', '四室两厅', '360402********2554', DATE_SUB(CURDATE(), INTERVAL 186 DAY), 1, '黄先生/黄女士 139****3973', 1),
  (43, 65, '朱宇轩', 'B4', '4栋1单元1303', '13910004110', '89.5', '两室一厅', '360402********2591', DATE_SUB(CURDATE(), INTERVAL 189 DAY), 1, '朱先生/朱女士 139****4110', 1),
  (44, 66, '梁洋', 'B5', '5栋2单元1804', '13910004247', '108.2', '三室两厅', '360402********2628', DATE_SUB(CURDATE(), INTERVAL 192 DAY), 1, '梁先生/梁女士 139****4247', 1),
  (45, 67, '于鹏', 'B6', '6栋3单元0301', '13910004384', '128.6', '四室两厅', '360402********2665', DATE_SUB(CURDATE(), INTERVAL 195 DAY), 1, '于先生/于女士 139****4384', 1),
  (46, 68, '许诗涵', 'B7', '7栋1单元0802', '13910004521', '96.4', '两室两厅', '360402********2702', DATE_SUB(CURDATE(), INTERVAL 198 DAY), 1, '许先生/许女士 139****4521', 1),
  (47, 69, '李磊', 'B8', '8栋2单元1303', '13910004658', '142.8', '四室两厅', '360402********2739', DATE_SUB(CURDATE(), INTERVAL 201 DAY), 1, '李先生/李女士 139****4658', 1),
  (48, 70, '周桂英', 'B9', '9栋3单元1804', '13910004795', '89.5', '两室一厅', '360402********2776', DATE_SUB(CURDATE(), INTERVAL 204 DAY), 1, '周先生/周女士 139****4795', 1),
  (49, 71, '林一鸣', 'B10', '10栋1单元0301', '13910004932', '108.2', '三室两厅', '360402********2813', DATE_SUB(CURDATE(), INTERVAL 207 DAY), 1, '林先生/林女士 139****4932', 1),
  (50, 72, '郑强', 'B11', '11栋2单元0802', '13910005069', '128.6', '四室两厅', '360402********2850', DATE_SUB(CURDATE(), INTERVAL 210 DAY), 1, '郑先生/郑女士 139****5069', 1),
  (51, 73, '萧刚', 'B12', '12栋3单元1303', '13910005206', '96.4', '两室两厅', '360402********2887', DATE_SUB(CURDATE(), INTERVAL 213 DAY), 1, '萧先生/萧女士 139****5206', 1),
  (52, 74, '沈欣怡', 'B13', '13栋1单元1804', '13910005343', '142.8', '四室两厅', '360402********2924', DATE_SUB(CURDATE(), INTERVAL 216 DAY), 1, '沈先生/沈女士 139****5343', 1),
  (53, 75, '刘秀英', 'B14', '14栋2单元0301', '13910005480', '89.5', '两室一厅', '360402********2961', DATE_SUB(CURDATE(), INTERVAL 219 DAY), 1, '刘先生/刘女士 139****5480', 1),
  (54, 76, '徐平', 'B15', '15栋3单元0802', '13910005617', '108.2', '三室两厅', '360402********2998', DATE_SUB(CURDATE(), INTERVAL 222 DAY), 1, '徐先生/徐女士 139****5617', 1),
  (55, 77, '郭俊杰', 'B16', '16栋1单元1303', '13910005754', '128.6', '四室两厅', '360402********3035', DATE_SUB(CURDATE(), INTERVAL 225 DAY), 1, '郭先生/郭女士 139****5754', 1),
  (56, 78, '韩静', 'B17', '17栋2单元1804', '13910005891', '96.4', '两室两厅', '360402********3072', DATE_SUB(CURDATE(), INTERVAL 228 DAY), 1, '韩先生/韩女士 139****5891', 1),
  (57, 79, '曹霞', 'B18', '18栋3单元0301', '13910006028', '142.8', '四室两厅', '360402********3109', DATE_SUB(CURDATE(), INTERVAL 231 DAY), 1, '曹先生/曹女士 139****6028', 1),
  (58, 80, '彭梓萱', 'B19', '19栋1单元0802', '13910006165', '89.5', '两室一厅', '360402********3146', DATE_SUB(CURDATE(), INTERVAL 234 DAY), 1, '彭先生/彭女士 139****6165', 1),
  (59, 81, '杨敏', 'B20', '20栋2单元1303', '13910006302', '108.2', '三室两厅', '360402********3183', DATE_SUB(CURDATE(), INTERVAL 237 DAY), 1, '杨先生/杨女士 139****6302', 1),
  (60, 82, '胡超', 'B21', '21栋3单元1804', '13910006439', '128.6', '四室两厅', '360402********3220', DATE_SUB(CURDATE(), INTERVAL 240 DAY), 1, '胡先生/胡女士 139****6439', 1);

UPDATE owner SET area=96.5, house_type='三室两厅', id_card='360402********2029', move_in_date=DATE_SUB(CURDATE(), INTERVAL 221 DAY), status=1, emergency_contact='家属 139****4011' WHERE id=1;
UPDATE owner SET area=118, house_type='两室两厅', id_card='360402********2058', move_in_date=DATE_SUB(CURDATE(), INTERVAL 242 DAY), status=1, emergency_contact='家属 139****4022' WHERE id=2;
UPDATE owner SET area=135.5, house_type='四室两厅', id_card='360402********2087', move_in_date=DATE_SUB(CURDATE(), INTERVAL 263 DAY), status=1, emergency_contact='家属 139****4033' WHERE id=3;
UPDATE owner SET area=88, house_type='三室两厅', id_card='360402********2116', move_in_date=DATE_SUB(CURDATE(), INTERVAL 284 DAY), status=1, emergency_contact='家属 139****4044' WHERE id=4;
UPDATE owner SET area=102.3, house_type='两室两厅', id_card='360402********2145', move_in_date=DATE_SUB(CURDATE(), INTERVAL 305 DAY), status=1, emergency_contact='家属 139****4055' WHERE id=5;
UPDATE owner SET area=126.8, house_type='四室两厅', id_card='360402********2174', move_in_date=DATE_SUB(CURDATE(), INTERVAL 326 DAY), status=1, emergency_contact='家属 139****4066' WHERE id=6;
UPDATE owner SET area=110.2, house_type='三室两厅', id_card='360402********2203', move_in_date=DATE_SUB(CURDATE(), INTERVAL 347 DAY), status=1, emergency_contact='家属 139****4077' WHERE id=7;
UPDATE owner SET area=92.6, house_type='两室两厅', id_card='360402********2232', move_in_date=DATE_SUB(CURDATE(), INTERVAL 368 DAY), status=1, emergency_contact='家属 139****4088' WHERE id=8;
UPDATE owner SET area=140, house_type='四室两厅', id_card='360402********2261', move_in_date=DATE_SUB(CURDATE(), INTERVAL 389 DAY), status=1, emergency_contact='家属 139****4099' WHERE id=9;
UPDATE owner SET area=99.8, house_type='三室两厅', id_card='360402********2290', move_in_date=DATE_SUB(CURDATE(), INTERVAL 410 DAY), status=1, emergency_contact='家属 139****4110' WHERE id=10;
UPDATE owner SET area=121.5, house_type='两室两厅', id_card='360402********2319', move_in_date=DATE_SUB(CURDATE(), INTERVAL 431 DAY), status=1, emergency_contact='家属 139****4121' WHERE id=11;
UPDATE owner SET area=145, house_type='四室两厅', id_card='360402********2348', move_in_date=DATE_SUB(CURDATE(), INTERVAL 452 DAY), status=1, emergency_contact='家属 139****4132' WHERE id=12;

-- ---------- 工作人员档案：保安 3 / 绿化 2 / 设备 2 ----------
INSERT INTO staff (id, user_id, staff_no, name, post, job_title, phone, hire_date, id_last4, emergency_contact, status, community_id) VALUES
  (1, 28, 'S001', '赵铁柱', 'security', '保安队长', '13900001001', DATE_SUB(CURDATE(), INTERVAL 337 DAY), '3053', '家属 139****5019', 1, 1),
  (2, 29, 'S002', '孙立', 'security', '门岗保安', '13900001002', DATE_SUB(CURDATE(), INTERVAL 374 DAY), '3106', '家属 139****5038', 1, 1),
  (3, 30, 'S003', '周保国', 'security', '巡逻保安', '13900001003', DATE_SUB(CURDATE(), INTERVAL 411 DAY), '3159', '家属 139****5057', 1, 1),
  (4, 31, 'G001', '李园', 'greening', '绿化养护员', '13900002001', DATE_SUB(CURDATE(), INTERVAL 448 DAY), '3212', '家属 139****5076', 1, 1),
  (5, 32, 'G002', '钱芳', 'greening', '绿化养护员', '13900002002', DATE_SUB(CURDATE(), INTERVAL 485 DAY), '3265', '家属 139****5095', 1, 1),
  (6, 33, 'E001', '吴国庆', 'equipment', '设备管理员', '13900003001', DATE_SUB(CURDATE(), INTERVAL 522 DAY), '3318', '家属 139****5114', 1, 1),
  (7, 34, 'E002', '郑伟', 'equipment', '电梯安全管理员', '13900003002', DATE_SUB(CURDATE(), INTERVAL 559 DAY), '3371', '家属 139****5133', 1, 1);

-- ---------- 工作人员证书（含 30 天内到期，前端标红） ----------
INSERT INTO staff_certificate (staff_type, staff_id, staff_name, cert_name, cert_no, issuer, issue_date, expire_date, status, community_id) VALUES
  ('worker', 1, '张建国', '低压电工作业证', 'T360402001', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 220 DAY), 1, 1),
  ('worker', 1, '张建国', '高处作业证', 'G360402001', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 130 DAY), 1, 1),
  ('worker', 2, '刘强', '家电维修工职业资格证', 'J360402002', '九江市职业技能鉴定中心', DATE_ADD(CURDATE(), INTERVAL -900 DAY), DATE_ADD(CURDATE(), INTERVAL 95 DAY), 1, 1),
  ('worker', 2, '刘强', '低压电工证', 'T360402002', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 380 DAY), 1, 1),
  ('worker', 3, '陈刚', '木工职业资格证', 'M360402003', '九江市职业技能鉴定中心', DATE_ADD(CURDATE(), INTERVAL -800 DAY), DATE_ADD(CURDATE(), INTERVAL 300 DAY), 1, 1),
  ('worker', 3, '陈刚', '高处作业证', 'G360402003', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -400 DAY), DATE_ADD(CURDATE(), INTERVAL 55 DAY), 1, 1),
  ('worker', 4, '王海', '低压电工证', 'T360402004', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 24 DAY), 1, 1),
  ('worker', 4, '王海', '管道工职业资格证', 'P360402004', '九江市职业技能鉴定中心', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 170 DAY), 1, 1),
  ('worker', 5, '李娜', '家电维修工职业资格证', 'J360402005', '九江市职业技能鉴定中心', DATE_ADD(CURDATE(), INTERVAL -800 DAY), DATE_ADD(CURDATE(), INTERVAL 250 DAY), 1, 1),
  ('worker', 5, '李娜', '低压电工证', 'T360402005', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 18 DAY), 1, 1),
  ('worker', 6, '赵鹏', '电梯维修作业证', 'D360402006', '江西省市场监督管理局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 14 DAY), 1, 1),
  ('worker', 6, '赵鹏', '特种设备作业人员证', 'TZ360402006', '江西省市场监督管理局', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 180 DAY), 1, 1),
  ('worker', 7, '孙涛', '木工职业资格证', 'M360402007', '九江市职业技能鉴定中心', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 80 DAY), 1, 1),
  ('worker', 8, '周敏', '低压电工证', 'T360402008', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 29 DAY), 1, 1),
  ('worker', 8, '周敏', '高处作业证', 'G360402008', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -900 DAY), DATE_ADD(CURDATE(), INTERVAL -6 DAY), 0, 1),
  ('worker', 9, '马超', '消防设施操作员证', 'X360402009', '应急管理部消防救援局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 11 DAY), 1, 1),
  ('worker', 9, '马超', '注册消防工程师', 'R360402009', '人力资源和社会保障部', DATE_ADD(CURDATE(), INTERVAL -800 DAY), DATE_ADD(CURDATE(), INTERVAL 500 DAY), 1, 1),
  ('worker', 10, '郭静', '弱电工程师证', 'E360402010', '工业和信息化部人才交流中心', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 210 DAY), 1, 1),
  ('worker', 11, '何勇', '管道工职业资格证', 'P360402011', '九江市职业技能鉴定中心', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 160 DAY), 1, 1),
  ('worker', 12, '高敏', '低压电工证', 'T360402012', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 90 DAY), 1, 1),
  ('worker', 12, '高敏', '焊工证', 'H360402012', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -700 DAY), DATE_ADD(CURDATE(), INTERVAL 75 DAY), 1, 1),
  ('security', 1, '赵铁柱', '保安员证', 'BA360402001', '九江市公安局', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 300 DAY), 1, 1),
  ('security', 2, '孙立', '保安员证', 'BA360402002', '九江市公安局', DATE_ADD(CURDATE(), INTERVAL -800 DAY), DATE_ADD(CURDATE(), INTERVAL 12 DAY), 1, 1),
  ('security', 3, '周保国', '保安员证', 'BA360402003', '九江市公安局', DATE_ADD(CURDATE(), INTERVAL -400 DAY), DATE_ADD(CURDATE(), INTERVAL 240 DAY), 1, 1),
  ('security', 3, '周保国', '消防设施操作员证', 'X360402003', '应急管理部消防救援局', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 220 DAY), 1, 1),
  ('greening', 4, '李园', '绿化养护工证', 'L360402001', '九江市园林绿化行业协会', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 180 DAY), 1, 1),
  ('greening', 5, '钱芳', '绿化养护工证', 'L360402002', '九江市园林绿化行业协会', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 28 DAY), 1, 1),
  ('equipment', 6, '吴国庆', '低压电工证', 'T360402006', '九江市应急管理局', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY), 1, 1),
  ('equipment', 6, '吴国庆', '消防设施操作员证', 'X360402006', '应急管理部消防救援局', DATE_ADD(CURDATE(), INTERVAL -500 DAY), DATE_ADD(CURDATE(), INTERVAL 25 DAY), 1, 1),
  ('equipment', 7, '郑伟', '电梯维修作业证', 'D360402007', '江西省市场监督管理局', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 16 DAY), 1, 1),
  ('equipment', 7, '郑伟', '特种设备作业人员证', 'TZ360402007', '江西省市场监督管理局', DATE_ADD(CURDATE(), INTERVAL -600 DAY), DATE_ADD(CURDATE(), INTERVAL 100 DAY), 1, 1);

-- ---------- 新增工单 22~80（覆盖 B1~B35，含待处理/处理中/已完成/已取消） ----------
INSERT INTO repair_order (id, order_no, owner_id, owner_name, building, room, fault_type, description, photos, priority, status, draft, assigned_worker_id, assigned_worker_name, accepted_at, dispatched_at, started_at, finished_at, archive_id, log, created_at, owner_accepted, accepted_time, accept_note, parent_order_id, cancel_at, cancel_reason, cancel_by, community_id) VALUES
  (22, 'WO202612022', 35, '曾杰', 'B31', '31栋2单元1303', '水管漏水', '厨房水槽下水管接口渗水，地面有积水，已用盆临时接水，请尽快上门处理。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"曾杰","note":"业主线上提交"}]', NOW() - INTERVAL 200 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (23, 'WO202612023', 42, '黄华', 'B3', '3栋3单元0802', '电路故障', '使用大功率电器时频繁跳闸，影响正常生活，需要排查线路。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"黄华","note":"业主线上提交"}]', NOW() - INTERVAL 209 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (24, 'WO202612024', 49, '林一鸣', 'B10', '10栋1单元0301', '电梯故障', '电梯困人已救出，但仍无法正常运行，需立即处理。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 2, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"接线员代报","by":"小林（接线员）","note":"来源：业主电话报修"}]', NOW() - INTERVAL 218 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (25, 'WO202612025', 56, '韩静', 'B17', '17栋2单元1804', '门锁门窗', '入户门锁芯老化，开关门困难，需要更换锁芯。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"韩静","note":"业主线上提交"}]', NOW() - INTERVAL 227 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (26, 'WO202612026', 3, '陈静', 'B4', '4栋1单元1503', '燃气问题', '燃气热水器点火后很快熄灭，显示故障代码。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"陈静","note":"业主线上提交"}]', NOW() - INTERVAL 236 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (27, 'WO202612027', 10, '冯磊', 'B2', '2栋1单元1803', '照明灯具', '客厅吸顶灯闪烁，疑似镇流器故障。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 2, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"冯磊","note":"业主线上提交"}]', NOW() - INTERVAL 5 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (28, 'WO202612028', 17, '曹霞', 'B13', '13栋2单元0301', '公共设施', '地下车库排水渠盖板破损，车辆经过有异响，存在安全隐患。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"接线员代报","by":"小林（接线员）","note":"来源：业主电话报修"}]', NOW() - INTERVAL 14 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (29, 'WO202612029', 24, '王雨欣', 'B20', '20栋3单元1804', '其他', '阳台雨水管堵塞，雨天排水不畅。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"王雨欣","note":"业主线上提交"}]', NOW() - INTERVAL 23 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (30, 'WO202612030', 31, '吴嘉怡', 'B27', '27栋1单元1303', '水管漏水', '阳台洗衣机进水管接口渗水，地面湿滑，担心漏到楼下。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 0, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"吴嘉怡","note":"业主线上提交"}]', NOW() - INTERVAL 32 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (31, 'WO202612031', 38, '马军', 'B34', '34栋2单元0802', '电路故障', '客厅插座无电，其他房间正常，疑似线路或空开问题。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 1, 0, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"马军","note":"业主线上提交"}]', NOW() - INTERVAL 41 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (32, 'WO202612032', 45, '于鹏', 'B6', '6栋3单元0301', '电梯故障', '电梯关门缓慢，门机有异响，请尽快检修。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 0, 1, 0, 5, '李娜', NOW() - INTERVAL 49 HOUR, NOW() - INTERVAL 89 HOUR, NOW() - INTERVAL 49 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"于鹏","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：李娜"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"李娜","note":"上门维修"}]', NOW() - INTERVAL 50 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (33, 'WO202612033', 52, '沈欣怡', 'B13', '13栋1单元1804', '门锁门窗', '单元门闭门器损坏，门无法自动回弹。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 1, 1, 0, 10, '郭静', NOW() - INTERVAL 58 HOUR, NOW() - INTERVAL 98 HOUR, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"沈欣怡","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：郭静"}]', NOW() - INTERVAL 59 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (34, 'WO202612034', 59, '杨敏', 'B20', '20栋2单元1303', '燃气问题', '灶台点火困难，怀疑燃气软管老化，请安排专业人员检查。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 0, 1, 0, 3, '陈刚', NOW() - INTERVAL 67 HOUR, NOW() - INTERVAL 7 HOUR, NOW() - INTERVAL 7 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"杨敏","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：陈刚"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"陈刚","note":"上门维修"}]', NOW() - INTERVAL 68 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (35, 'WO202612035', 6, '周杰', 'B6', '6栋2单元1201', '照明灯具', '地下车库照明灯管损坏 3 根，光线昏暗。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 2, 1, 0, 8, '周敏', NOW() - INTERVAL 76 HOUR, NOW() - INTERVAL 16 HOUR, NOW() - INTERVAL 16 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"周杰","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：周敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"周敏","note":"上门维修"}]', NOW() - INTERVAL 77 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (36, 'WO202612036', 13, '刘秀英', 'B9', '9栋1单元0301', '公共设施', '小区健身器材螺丝松动，存在安全隐患。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1, 1, 0, 1, '张建国', NOW() - INTERVAL 85 HOUR, NOW() - INTERVAL 25 HOUR, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"刘秀英","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：张建国"}]', NOW() - INTERVAL 86 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (37, 'WO202612037', 20, '胡超', 'B16', '16栋2单元1804', '其他', '空调外机支架锈蚀，担心存在安全隐患。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 0, 1, 0, 6, '赵鹏', NOW() - INTERVAL 94 HOUR, NOW() - INTERVAL 34 HOUR, NOW() - INTERVAL 34 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"胡超","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：赵鹏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"赵鹏","note":"上门维修"}]', NOW() - INTERVAL 95 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (38, 'WO202612038', 27, '宋浩然', 'B23', '23栋3单元1303', '水管漏水', '卫生间花洒软管接头破裂漏水，水量较大，需要更换软管。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 0, 1, 0, 11, '何勇', NOW() - INTERVAL 103 HOUR, NOW() - INTERVAL 43 HOUR, NOW() - INTERVAL 43 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"宋浩然","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：何勇"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"何勇","note":"上门维修"}]', NOW() - INTERVAL 104 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (39, 'WO202612039', 34, '程晨曦', 'B30', '30栋1单元0802', '电路故障', '入户配电箱有焦糊味，已断电等待检修，情况紧急。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 1, 1, 0, 4, '王海', NOW() - INTERVAL 112 HOUR, NOW() - INTERVAL 52 HOUR, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"程晨曦","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：王海"}]', NOW() - INTERVAL 113 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (40, 'WO202612040', 41, '吕勇', 'B2', '2栋2单元0301', '电梯故障', '电梯运行时有异响，偶尔停层不准，存在安全隐患。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 0, 1, 0, 9, '马超', NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 61 HOUR, NOW() - INTERVAL 1 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"吕勇","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：马超"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"马超","note":"上门维修"}]', NOW() - INTERVAL 122 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (41, 'WO202612041', 48, '周桂英', 'B9', '9栋3单元1804', '门锁门窗', '卧室窗户把手松动，关不严，雨天渗水。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 0, 1, 0, 2, '刘强', NOW() - INTERVAL 10 HOUR, NOW() - INTERVAL 70 HOUR, NOW() - INTERVAL 10 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"周桂英","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：刘强"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"刘强","note":"上门维修"}]', NOW() - INTERVAL 131 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (42, 'WO202612042', 55, '郭俊杰', 'B16', '16栋1单元1303', '燃气问题', '厨房闻到轻微燃气味，已关闭总阀并开窗通风。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 2, 1, 0, 7, '孙涛', NOW() - INTERVAL 19 HOUR, NOW() - INTERVAL 79 HOUR, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"郭俊杰","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：孙涛"}]', NOW() - INTERVAL 140 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (43, 'WO202612043', 2, '刘洋', 'B1', '1栋2单元0805', '照明灯具', '楼道感应灯不亮，夜间出行不便，需要更换灯具。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 0, 1, 0, 12, '高敏', NOW() - INTERVAL 28 HOUR, NOW() - INTERVAL 88 HOUR, NOW() - INTERVAL 28 HOUR, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"刘洋","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：高敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"高敏","note":"上门维修"}]', NOW() - INTERVAL 149 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (44, 'WO202612044', 9, '王芳', 'B1', '1栋3单元0502', '公共设施', '单元门禁读卡器失灵，刷卡没反应。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 0, 2, 0, 5, '李娜', NOW() - INTERVAL 37 HOUR, NOW() - INTERVAL 97 HOUR, NOW() - INTERVAL 37 HOUR, NOW() - INTERVAL 37 HOUR, 5, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"王芳","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：李娜"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"李娜","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"李娜","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"王芳","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 43 HOUR, 1, NOW() - INTERVAL 13 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (45, 'WO202612045', 16, '韩静', 'B12', '12栋1单元1804', '其他', '楼道墙面瓷砖空鼓脱落，需要修补。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 1, 2, 0, 10, '郭静', NOW() - INTERVAL 46 HOUR, NOW() - INTERVAL 6 HOUR, NOW() - INTERVAL 46 HOUR, NOW() - INTERVAL 6 HOUR, 6, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"韩静","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：郭静"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"郭静","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"郭静","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"韩静","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 34 HOUR, 1, NOW() - INTERVAL 16 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (46, 'WO202612046', 23, '邓明', 'B19', '19栋2单元1303', '水管漏水', '厨房水槽下水管接口渗水，地面有积水，已用盆临时接水，请尽快上门处理。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 0, 2, 0, 3, '陈刚', NOW() - INTERVAL 55 HOUR, NOW() - INTERVAL 15 HOUR, NOW() - INTERVAL 55 HOUR, NOW() - INTERVAL 15 HOUR, 7, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"邓明","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：陈刚"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"陈刚","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"陈刚","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"邓明","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 21 HOUR, 1, NOW() - INTERVAL 19 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (47, 'WO202612047', 30, '张子涵', 'B26', '26栋3单元0802', '电路故障', '使用大功率电器时频繁跳闸，影响正常生活，需要排查线路。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 0, 2, 0, 8, '周敏', NOW() - INTERVAL 64 HOUR, NOW() - INTERVAL 24 HOUR, NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 24 HOUR, 8, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"张子涵","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：周敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"周敏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"周敏","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"张子涵","note":"已验收，维修效果满意"},{"time":"2026-12-16 09:00:00","action":"申请返修","by":"张子涵","note":"维修后仍有轻微渗水，申请返修"}]', NOW() - INTERVAL 30 HOUR, 2, NOW() - INTERVAL 2 HOUR, '维修后仍有轻微渗水，申请返修', NULL, NULL, '', '', 1),
  (48, 'WO202612048', 37, '孙子墨', 'B33', '33栋1单元0301', '电梯故障', '电梯困人已救出，但仍无法正常运行，需立即处理。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 1, 2, 0, 1, '张建国', NOW() - INTERVAL 73 HOUR, NOW() - INTERVAL 33 HOUR, NOW() - INTERVAL 13 HOUR, NOW() - INTERVAL 33 HOUR, 9, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"孙子墨","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：张建国"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"张建国","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"张建国","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"孙子墨","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 36 HOUR, 1, NOW() - INTERVAL 5 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (49, 'WO202612049', 44, '梁洋', 'B5', '5栋2单元1804', '门锁门窗', '入户门锁芯老化，开关门困难，需要更换锁芯。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 2, 2, 0, 6, '赵鹏', NOW() - INTERVAL 82 HOUR, NOW() - INTERVAL 42 HOUR, NOW() - INTERVAL 22 HOUR, NOW() - INTERVAL 2 HOUR, 10, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"梁洋","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：赵鹏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"赵鹏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"赵鹏","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"梁洋","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 3 HOUR, 1, NOW() - INTERVAL 8 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (50, 'WO202612050', 51, '萧刚', 'B12', '12栋3单元1303', '燃气问题', '燃气热水器点火后很快熄灭，显示故障代码。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 0, 2, 0, 11, '何勇', NOW() - INTERVAL 91 HOUR, NOW() - INTERVAL 51 HOUR, NOW() - INTERVAL 31 HOUR, NOW() - INTERVAL 11 HOUR, 11, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"萧刚","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：何勇"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"何勇","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"何勇","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"萧刚","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 39 HOUR, 1, NOW() - INTERVAL 11 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (51, 'WO202612051', 58, '彭梓萱', 'B19', '19栋1单元0802', '照明灯具', '客厅吸顶灯闪烁，疑似镇流器故障。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 1, 2, 0, 4, '王海', NOW() - INTERVAL 100 HOUR, NOW() - INTERVAL 60 HOUR, NOW() - INTERVAL 40 HOUR, NOW() - INTERVAL 20 HOUR, 12, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"彭梓萱","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：王海"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"王海","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"王海","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"彭梓萱","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 23 HOUR, 1, NOW() - INTERVAL 14 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (52, 'WO202612052', 5, '孙丽', 'B5', '5栋1单元0902', '公共设施', '地下车库排水渠盖板破损，车辆经过有异响，存在安全隐患。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 0, 2, 0, 9, '马超', NOW() - INTERVAL 109 HOUR, NOW() - INTERVAL 69 HOUR, NOW() - INTERVAL 49 HOUR, NOW() - INTERVAL 29 HOUR, 13, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"孙丽","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：马超"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"马超","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"马超","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"孙丽","note":"已验收，维修效果满意"},{"time":"2026-12-16 09:00:00","action":"申请返修","by":"孙丽","note":"维修后仍有轻微渗水，申请返修"}]', NOW() - INTERVAL 35 HOUR, 2, NOW() - INTERVAL 17 HOUR, '维修后仍有轻微渗水，申请返修', NULL, NULL, '', '', 1),
  (53, 'WO202612053', 12, '何军', 'B4', '4栋2单元2101', '其他', '阳台雨水管堵塞，雨天排水不畅。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 0, 2, 0, 2, '刘强', NOW() - INTERVAL 118 HOUR, NOW() - INTERVAL 78 HOUR, NOW() - INTERVAL 58 HOUR, NOW() - INTERVAL 38 HOUR, 14, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"何军","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：刘强"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"刘强","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"刘强","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"何军","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 44 HOUR, 1, NOW() - INTERVAL 20 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (54, 'WO202612054', 19, '杨敏', 'B15', '15栋1单元1303', '水管漏水', '阳台洗衣机进水管接口渗水，地面湿滑，担心漏到楼下。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 1, 2, 0, 7, '孙涛', NOW() - INTERVAL 7 HOUR, NOW() - INTERVAL 87 HOUR, NOW() - INTERVAL 7 HOUR, NOW() - INTERVAL 7 HOUR, 15, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"杨敏","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：孙涛"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"孙涛","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"孙涛","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"杨敏","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 10 HOUR, 1, NOW() - INTERVAL 3 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (55, 'WO202612055', 26, '高涛', 'B22', '22栋2单元0802', '电路故障', '客厅插座无电，其他房间正常，疑似线路或空开问题。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 0, 2, 0, 12, '高敏', NOW() - INTERVAL 16 HOUR, NOW() - INTERVAL 96 HOUR, NOW() - INTERVAL 16 HOUR, NOW() - INTERVAL 16 HOUR, 16, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"高涛","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：高敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"高敏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"高敏","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"高涛","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 44 HOUR, 1, NOW() - INTERVAL 6 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (56, 'WO202612056', 33, '谢飞', 'B29', '29栋3单元0301', '电梯故障', '电梯关门缓慢，门机有异响，请尽快检修。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 2, 2, 0, 5, '李娜', NOW() - INTERVAL 25 HOUR, NOW() - INTERVAL 5 HOUR, NOW() - INTERVAL 25 HOUR, NOW() - INTERVAL 25 HOUR, 17, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"谢飞","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：李娜"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"李娜","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"李娜","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"谢飞","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 26 HOUR, 1, NOW() - INTERVAL 9 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (57, 'WO202612057', 40, '袁佳琪', 'B1', '1栋1单元1804', '门锁门窗', '单元门闭门器损坏，门无法自动回弹。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 1, 2, 0, 10, '郭静', NOW() - INTERVAL 34 HOUR, NOW() - INTERVAL 14 HOUR, NOW() - INTERVAL 34 HOUR, NOW() - INTERVAL 34 HOUR, 18, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"袁佳琪","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：郭静"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"郭静","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"郭静","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"袁佳琪","note":"已验收，维修效果满意"}]', NOW() - INTERVAL 37 HOUR, 1, NOW() - INTERVAL 12 HOUR, '已验收，维修效果满意', NULL, NULL, '', '', 1),
  (58, 'WO202612058', 47, '李磊', 'B8', '8栋2单元1303', '燃气问题', '灶台点火困难，怀疑燃气软管老化，请安排专业人员检查。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 0, 2, 0, 3, '陈刚', NOW() - INTERVAL 43 HOUR, NOW() - INTERVAL 23 HOUR, NOW() - INTERVAL 43 HOUR, NOW() - INTERVAL 3 HOUR, 19, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"李磊","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：陈刚"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"陈刚","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"陈刚","note":"维修结果已归档"},{"time":"2026-12-16 08:00:00","action":"业主验收","by":"李磊","note":"已验收，维修效果满意"},{"time":"2026-12-16 09:00:00","action":"申请返修","by":"李磊","note":"维修后仍有轻微渗水，申请返修"}]', NOW() - INTERVAL 9 HOUR, 2, NOW() - INTERVAL 15 HOUR, '维修后仍有轻微渗水，申请返修', NULL, NULL, '', '', 1),
  (59, 'WO202612059', 54, '徐平', 'B15', '15栋3单元0802', '照明灯具', '地下车库照明灯管损坏 3 根，光线昏暗。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 0, 2, 0, 8, '周敏', NOW() - INTERVAL 52 HOUR, NOW() - INTERVAL 32 HOUR, NOW() - INTERVAL 52 HOUR, NOW() - INTERVAL 12 HOUR, 20, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"徐平","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：周敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"周敏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"周敏","note":"维修结果已归档"}]', NOW() - INTERVAL 18 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (60, 'WO202612060', 1, '李明', 'B2', '2栋3单元1202', '公共设施', '小区健身器材螺丝松动，存在安全隐患。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1, 2, 0, 1, '张建国', NOW() - INTERVAL 61 HOUR, NOW() - INTERVAL 41 HOUR, NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 21 HOUR, 21, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"李明","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：张建国"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"张建国","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"张建国","note":"维修结果已归档"}]', NOW() - INTERVAL 49 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (61, 'WO202612061', 8, '郑强', 'B8', '8栋2单元1601', '其他', '空调外机支架锈蚀，担心存在安全隐患。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 0, 2, 0, 6, '赵鹏', NOW() - INTERVAL 70 HOUR, NOW() - INTERVAL 50 HOUR, NOW() - INTERVAL 10 HOUR, NOW() - INTERVAL 30 HOUR, 22, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"郑强","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：赵鹏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"赵鹏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"赵鹏","note":"维修结果已归档"}]', NOW() - INTERVAL 36 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (62, 'WO202612062', 15, '郭俊杰', 'B11', '11栋3单元1303', '水管漏水', '卫生间花洒软管接头破裂漏水，水量较大，需要更换软管。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 0, 2, 0, 11, '何勇', NOW() - INTERVAL 79 HOUR, NOW() - INTERVAL 59 HOUR, NOW() - INTERVAL 19 HOUR, NOW() - INTERVAL 39 HOUR, 23, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"郭俊杰","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：何勇"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"何勇","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"何勇","note":"维修结果已归档"}]', NOW() - INTERVAL 45 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (63, 'WO202612063', 22, '冯娜', 'B18', '18栋1单元0802', '电路故障', '入户配电箱有焦糊味，已断电等待检修，情况紧急。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 2, 2, 0, 4, '王海', NOW() - INTERVAL 88 HOUR, NOW() - INTERVAL 68 HOUR, NOW() - INTERVAL 28 HOUR, NOW() - INTERVAL 8 HOUR, 24, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"冯娜","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：王海"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"王海","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"王海","note":"维修结果已归档"}]', NOW() - INTERVAL 9 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (64, 'WO202612064', 29, '傅艳', 'B25', '25栋2单元0301', '电梯故障', '电梯运行时有异响，偶尔停层不准，存在安全隐患。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 0, 2, 0, 9, '马超', NOW() - INTERVAL 97 HOUR, NOW() - INTERVAL 77 HOUR, NOW() - INTERVAL 37 HOUR, NOW() - INTERVAL 17 HOUR, 25, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"傅艳","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：马超"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"马超","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"马超","note":"维修结果已归档"}]', NOW() - INTERVAL 23 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (65, 'WO202612065', 36, '陈玉兰', 'B32', '32栋3单元1804', '门锁门窗', '卧室窗户把手松动，关不严，雨天渗水。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 0, 2, 0, 2, '刘强', NOW() - INTERVAL 106 HOUR, NOW() - INTERVAL 86 HOUR, NOW() - INTERVAL 46 HOUR, NOW() - INTERVAL 26 HOUR, 26, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"陈玉兰","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：刘强"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"刘强","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"刘强","note":"维修结果已归档"}]', NOW() - INTERVAL 54 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (66, 'WO202612066', 43, '朱宇轩', 'B4', '4栋1单元1303', '燃气问题', '厨房闻到轻微燃气味，已关闭总阀并开窗通风。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 1, 2, 0, 7, '孙涛', NOW() - INTERVAL 115 HOUR, NOW() - INTERVAL 95 HOUR, NOW() - INTERVAL 55 HOUR, NOW() - INTERVAL 35 HOUR, 27, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"朱宇轩","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：孙涛"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"孙涛","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"孙涛","note":"维修结果已归档"}]', NOW() - INTERVAL 38 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (67, 'WO202612067', 50, '郑强', 'B11', '11栋2单元0802', '照明灯具', '楼道感应灯不亮，夜间出行不便，需要更换灯具。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 0, 2, 0, 12, '高敏', NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 4 HOUR, 28, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"郑强","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：高敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"高敏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"高敏","note":"维修结果已归档"}]', NOW() - INTERVAL 10 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (68, 'WO202612068', 57, '曹霞', 'B18', '18栋3单元0301', '公共设施', '单元门禁读卡器失灵，刷卡没反应。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 0, 2, 0, 5, '李娜', NOW() - INTERVAL 13 HOUR, NOW() - INTERVAL 13 HOUR, NOW() - INTERVAL 13 HOUR, NOW() - INTERVAL 13 HOUR, 29, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"曹霞","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：李娜"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"李娜","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"李娜","note":"维修结果已归档"}]', NOW() - INTERVAL 19 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (69, 'WO202612069', 4, '赵磊', 'B3', '3栋2单元0601', '其他', '楼道墙面瓷砖空鼓脱落，需要修补。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 1, 2, 0, 10, '郭静', NOW() - INTERVAL 22 HOUR, NOW() - INTERVAL 22 HOUR, NOW() - INTERVAL 22 HOUR, NOW() - INTERVAL 22 HOUR, 30, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"赵磊","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：郭静"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"郭静","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"郭静","note":"维修结果已归档"}]', NOW() - INTERVAL 25 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (70, 'WO202612070', 11, '许静', 'B3', '3栋4单元0702', '水管漏水', '厨房水槽下水管接口渗水，地面有积水，已用盆临时接水，请尽快上门处理。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 2, 2, 0, 3, '陈刚', NOW() - INTERVAL 31 HOUR, NOW() - INTERVAL 31 HOUR, NOW() - INTERVAL 31 HOUR, NOW() - INTERVAL 31 HOUR, 31, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"许静","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：陈刚"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"陈刚","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"陈刚","note":"维修结果已归档"}]', NOW() - INTERVAL 59 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (71, 'WO202612071', 18, '彭梓萱', 'B14', '14栋3单元0802', '电路故障', '使用大功率电器时频繁跳闸，影响正常生活，需要排查线路。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 0, 2, 0, 8, '周敏', NOW() - INTERVAL 40 HOUR, NOW() - INTERVAL 40 HOUR, NOW() - INTERVAL 40 HOUR, NOW() - INTERVAL 40 HOUR, 32, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"彭梓萱","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：周敏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"周敏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"周敏","note":"维修结果已归档"}]', NOW() - INTERVAL 46 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (72, 'WO202612072', 25, '赵芳', 'B21', '21栋1单元0301', '电梯故障', '电梯困人已救出，但仍无法正常运行，需立即处理。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 1, 2, 0, 1, '张建国', NOW() - INTERVAL 49 HOUR, NOW() - INTERVAL 49 HOUR, NOW() - INTERVAL 49 HOUR, NOW() - INTERVAL 9 HOUR, 33, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"赵芳","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：张建国"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"张建国","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"张建国","note":"维修结果已归档"}]', NOW() - INTERVAL 12 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (73, 'WO202612073', 32, '何娟', 'B28', '28栋2单元1804', '门锁门窗', '入户门锁芯老化，开关门困难，需要更换锁芯。', '["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]', 0, 2, 0, 6, '赵鹏', NOW() - INTERVAL 58 HOUR, NOW() - INTERVAL 58 HOUR, NOW() - INTERVAL 58 HOUR, NOW() - INTERVAL 18 HOUR, 34, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"何娟","note":"业主线上提交"},{"time":"2026-12-15 10:00:00","action":"接单","by":"王芳","note":"后勤管理员接单"},{"time":"2026-12-15 10:20:00","action":"派单","by":"王芳","note":"指派维修人员：赵鹏"},{"time":"2026-12-15 11:00:00","action":"开始处理","by":"赵鹏","note":"上门维修"},{"time":"2026-12-15 12:30:00","action":"完成维修","by":"赵鹏","note":"维修结果已归档"}]', NOW() - INTERVAL 24 HOUR, 0, NULL, '', NULL, NULL, '', '', 1),
  (74, 'WO202612074', 39, '唐红', 'B35', '35栋3单元1303', '燃气问题', '燃气热水器点火后很快熄灭，显示故障代码。', '["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]', 0, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"唐红","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"业主自行解决，无需上门"}]', NOW() - INTERVAL 188 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 37 HOUR, '业主自行解决，无需上门', '王芳', 1),
  (75, 'WO202612075', 46, '许诗涵', 'B7', '7栋1单元0802', '照明灯具', '客厅吸顶灯闪烁，疑似镇流器故障。', '["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]', 1, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"许诗涵","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"重复报修，合并处理"}]', NOW() - INTERVAL 197 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 42 HOUR, '重复报修，合并处理', '王芳', 1),
  (76, 'WO202612076', 53, '刘秀英', 'B14', '14栋2单元0301', '公共设施', '地下车库排水渠盖板破损，车辆经过有异响，存在安全隐患。', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 0, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"刘秀英","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"业主自行解决，无需上门"}]', NOW() - INTERVAL 206 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 47 HOUR, '业主自行解决，无需上门', '王芳', 1),
  (77, 'WO202612077', 60, '胡超', 'B21', '21栋3单元1804', '其他', '阳台雨水管堵塞，雨天排水不畅。', '["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]', 2, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"胡超","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"重复报修，合并处理"}]', NOW() - INTERVAL 215 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 4 HOUR, '重复报修，合并处理', '王芳', 1),
  (78, 'WO202612078', 7, '吴敏', 'B7', '7栋1单元0803', '水管漏水', '阳台洗衣机进水管接口渗水，地面湿滑，担心漏到楼下。', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 1, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"吴敏","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"业主自行解决，无需上门"}]', NOW() - INTERVAL 224 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 9 HOUR, '业主自行解决，无需上门', '王芳', 1),
  (79, 'WO202612079', 14, '徐平', 'B10', '10栋2单元0802', '电路故障', '客厅插座无电，其他房间正常，疑似线路或空开问题。', '["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]', 0, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"徐平","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"重复报修，合并处理"}]', NOW() - INTERVAL 233 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 14 HOUR, '重复报修，合并处理', '王芳', 1),
  (80, 'WO202612080', 21, '罗思远', 'B17', '17栋3单元0301', '电梯故障', '电梯关门缓慢，门机有异响，请尽快检修。', '["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]', 0, 3, 0, NULL, '', NULL, NULL, NULL, NULL, NULL, '[{"time":"2026-12-15 09:30:00","action":"提交报修","by":"罗思远","note":"业主线上提交"},{"time":"2026-12-15 13:00:00","action":"取消工单","by":"王芳","note":"业主自行解决，无需上门"}]', NOW() - INTERVAL 2 HOUR, 0, NULL, '', NULL, NOW() - INTERVAL 19 HOUR, '业主自行解决，无需上门', '王芳', 1);

-- ---------- 新工单留档（含完工现场照片） ----------
INSERT INTO repair_archive (id, order_id, order_no, worker_id, worker_name, content, materials, photos, repair_time, community_id) VALUES
  (5, 44, 'WO202612044', 5, '李娜', '单元门禁读卡器失灵，刷卡没反应。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 37 HOUR, 1),
  (6, 45, 'WO202612045', 10, '郭静', '楼道墙面瓷砖空鼓脱落，需要修补。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 6 HOUR, 1),
  (7, 46, 'WO202612046', 3, '陈刚', '厨房水槽下水管接口渗水，地面有积水，已用盆临时接水，已上门处理完毕，测试正常。（已现场验收）', '[{"itemId":1,"name":"进水软管","qty":1}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 15 HOUR, 1),
  (8, 47, 'WO202612047', 8, '周敏', '使用大功率电器时频繁跳闸，影响正常生活，需要排查线路。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 24 HOUR, 1),
  (9, 48, 'WO202612048', 1, '张建国', '电梯困人已救出，但仍无法正常运行，需立即处理。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 33 HOUR, 1),
  (10, 49, 'WO202612049', 6, '赵鹏', '入户门锁芯老化，开关门困难，需要更换锁芯。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 2 HOUR, 1),
  (11, 50, 'WO202612050', 11, '何勇', '燃气热水器点火后很快熄灭，显示故障代码。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 11 HOUR, 1),
  (12, 51, 'WO202612051', 4, '王海', '客厅吸顶灯闪烁，疑似镇流器故障。（已现场验收）', '[{"itemId":12,"name":"LED 灯泡 12W","qty":2}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 20 HOUR, 1),
  (13, 52, 'WO202612052', 9, '马超', '地下车库排水渠盖板破损，车辆经过有异响，存在安全隐患。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 29 HOUR, 1),
  (14, 53, 'WO202612053', 2, '刘强', '阳台雨水管堵塞，雨天排水不畅。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 38 HOUR, 1),
  (15, 54, 'WO202612054', 7, '孙涛', '阳台洗衣机进水管接口渗水，地面湿滑，担心漏到楼下。（已现场验收）', '[{"itemId":1,"name":"进水软管","qty":1}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 7 HOUR, 1),
  (16, 55, 'WO202612055', 12, '高敏', '客厅插座无电，其他房间正常，疑似线路或空开问题。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 16 HOUR, 1),
  (17, 56, 'WO202612056', 5, '李娜', '电梯关门缓慢，门机有异响，请尽快检修。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 25 HOUR, 1),
  (18, 57, 'WO202612057', 10, '郭静', '单元门闭门器损坏，门无法自动回弹。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 34 HOUR, 1),
  (19, 58, 'WO202612058', 3, '陈刚', '灶台点火困难，怀疑燃气软管老化，请安排专业人员检查。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 3 HOUR, 1),
  (20, 59, 'WO202612059', 8, '周敏', '地下车库照明灯管损坏 3 根，光线昏暗。（已现场验收）', '[{"itemId":12,"name":"LED 灯泡 12W","qty":2}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 12 HOUR, 1),
  (21, 60, 'WO202612060', 1, '张建国', '小区健身器材螺丝松动，存在安全隐患。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 21 HOUR, 1),
  (22, 61, 'WO202612061', 6, '赵鹏', '空调外机支架锈蚀，担心存在安全隐患。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 30 HOUR, 1),
  (23, 62, 'WO202612062', 11, '何勇', '卫生间花洒软管接头破裂漏水，水量较大，已更换软管并做密封处理，试水正常。（已现场验收）', '[{"itemId":1,"name":"进水软管","qty":1}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 39 HOUR, 1),
  (24, 63, 'WO202612063', 4, '王海', '入户配电箱有焦糊味，已断电等待检修，情况紧急。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 8 HOUR, 1),
  (25, 64, 'WO202612064', 9, '马超', '电梯运行时有异响，偶尔停层不准，存在安全隐患。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 17 HOUR, 1),
  (26, 65, 'WO202612065', 2, '刘强', '卧室窗户把手松动，关不严，雨天渗水。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 26 HOUR, 1),
  (27, 66, 'WO202612066', 7, '孙涛', '厨房闻到轻微燃气味，已关闭总阀并开窗通风。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 35 HOUR, 1),
  (28, 67, 'WO202612067', 12, '高敏', '楼道感应灯不亮，夜间出行不便，需要更换灯具。（已现场验收）', '[{"itemId":12,"name":"LED 灯泡 12W","qty":2}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 4 HOUR, 1),
  (29, 68, 'WO202612068', 5, '李娜', '单元门禁读卡器失灵，刷卡没反应。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 13 HOUR, 1),
  (30, 69, 'WO202612069', 10, '郭静', '楼道墙面瓷砖空鼓脱落，需要修补。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 22 HOUR, 1),
  (31, 70, 'WO202612070', 3, '陈刚', '厨房水槽下水管接口渗水，地面有积水，已用盆临时接水，已上门处理完毕，测试正常。（已现场验收）', '[{"itemId":1,"name":"进水软管","qty":1}]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 31 HOUR, 1),
  (32, 71, 'WO202612071', 8, '周敏', '使用大功率电器时频繁跳闸，影响正常生活，需要排查线路。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 40 HOUR, 1),
  (33, 72, 'WO202612072', 1, '张建国', '电梯困人已救出，但仍无法正常运行，需立即处理。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 9 HOUR, 1),
  (34, 73, 'WO202612073', 6, '赵鹏', '入户门锁芯老化，开关门困难，需要更换锁芯。（已现场验收）', '[]', '["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]', NOW() - INTERVAL 18 HOUR, 1);

-- ---------- 新工单评价 ----------
INSERT INTO evaluation (id, order_id, order_no, owner_name, score, content, time, follow_up, follow_up_note) VALUES
  (5, 44, 'WO202612044', '王芳', 5, '维修师傅很专业，处理及时，现场也清理干净了。', NOW() - INTERVAL 13 HOUR, 0, ''),
  (6, 45, 'WO202612045', '韩静', 4, '整体满意，问题已解决。', NOW() - INTERVAL 16 HOUR, 0, ''),
  (7, 46, 'WO202612046', '邓明', 5, '维修师傅很专业，处理及时，现场也清理干净了。', NOW() - INTERVAL 19 HOUR, 0, ''),
  (8, 47, 'WO202612047', '张子涵', 3, '维修还可以，但等待时间偏长。', NOW() - INTERVAL 22 HOUR, 0, ''),
  (9, 48, 'WO202612048', '孙子墨', 2, '上门时间比预约晚了不少，希望改进。', NOW() - INTERVAL 25 HOUR, 1, '低分评价已自动触发回访整改流程，请后勤管理员跟进'),
  (10, 49, 'WO202612049', '梁洋', 5, '维修师傅很专业，处理及时，现场也清理干净了。', NOW() - INTERVAL 28 HOUR, 0, ''),
  (11, 50, 'WO202612050', '萧刚', 4, '整体满意，问题已解决。', NOW() - INTERVAL 1 HOUR, 0, ''),
  (12, 51, 'WO202612051', '彭梓萱', 5, '维修师傅很专业，处理及时，现场也清理干净了。', NOW() - INTERVAL 4 HOUR, 0, '');

-- ---------- 历史工单（1~21）补齐现场照片，历史留档（1~4）补齐完工照片 ----------
UPDATE repair_order SET photos='["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]' WHERE id=1;
UPDATE repair_order SET photos='["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]' WHERE id=2;
UPDATE repair_order SET photos='["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]' WHERE id=3;
UPDATE repair_order SET photos='["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]' WHERE id=4;
UPDATE repair_order SET photos='["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]' WHERE id=5;
UPDATE repair_order SET photos='["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]' WHERE id=6;
UPDATE repair_order SET photos='["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]' WHERE id=7;
UPDATE repair_order SET photos='["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]' WHERE id=8;
UPDATE repair_order SET photos='["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]' WHERE id=9;
UPDATE repair_order SET photos='["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]' WHERE id=10;
UPDATE repair_order SET photos='["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]' WHERE id=11;
UPDATE repair_order SET photos='["assets/images/photos/elevator-1.svg","assets/images/photos/elevator-2.svg"]' WHERE id=12;
UPDATE repair_order SET photos='["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]' WHERE id=13;
UPDATE repair_order SET photos='["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]' WHERE id=14;
UPDATE repair_order SET photos='["assets/images/photos/gas-1.svg","assets/images/photos/gas-2.svg"]' WHERE id=15;
UPDATE repair_order SET photos='["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]' WHERE id=16;
UPDATE repair_order SET photos='["assets/images/photos/other-1.svg","assets/images/photos/other-2.svg"]' WHERE id=17;
UPDATE repair_order SET photos='["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]' WHERE id=18;
UPDATE repair_order SET photos='["assets/images/photos/light-1.svg","assets/images/photos/light-2.svg"]' WHERE id=19;
UPDATE repair_order SET photos='["assets/images/photos/electric-1.svg","assets/images/photos/electric-2.svg"]' WHERE id=20;
UPDATE repair_order SET photos='["assets/images/photos/door-1.svg","assets/images/photos/door-2.svg"]' WHERE id=21;
UPDATE repair_archive SET photos='["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]' WHERE id=1;
UPDATE repair_archive SET photos='["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]' WHERE id=2;
UPDATE repair_archive SET photos='["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]' WHERE id=3;
UPDATE repair_archive SET photos='["assets/images/photos/fix-1.svg","assets/images/photos/fix-2.svg"]' WHERE id=4;

-- ---------- 排班：12 名维修人员未来 7 天（每天 3 班、每班 2 人） ----------
INSERT INTO schedule (worker_id, worker_name, date, shift, phone, note, adjusted, community_id) VALUES
  (1, '张建国', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'MORNING', '13800000003', '', 0, 1),
  (2, '刘强', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'MORNING', '13800000004', '', 0, 1),
  (3, '陈刚', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'EVENING', '13800000005', '', 0, 1),
  (4, '王海', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'EVENING', '13800000011', '', 0, 1),
  (5, '李娜', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'NIGHT', '13800000012', '', 0, 1),
  (6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'NIGHT', '13800000013', '', 0, 1),
  (7, '孙涛', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'MORNING', '13800000014', '', 0, 1),
  (8, '周敏', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'MORNING', '13800000015', '', 0, 1),
  (9, '马超', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'EVENING', '13800000024', '', 0, 1),
  (10, '郭静', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'EVENING', '13800000025', '', 0, 1),
  (11, '何勇', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'NIGHT', '13800000026', '', 0, 1),
  (12, '高敏', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'NIGHT', '13800000027', '', 0, 1),
  (1, '张建国', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'MORNING', '13800000003', '', 0, 1),
  (2, '刘强', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'MORNING', '13800000004', '', 0, 1),
  (3, '陈刚', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'EVENING', '13800000005', '', 0, 1),
  (4, '王海', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'EVENING', '13800000011', '', 0, 1),
  (5, '李娜', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'NIGHT', '13800000012', '', 0, 1),
  (6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'NIGHT', '13800000013', '', 0, 1),
  (7, '孙涛', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'MORNING', '13800000014', '', 0, 1),
  (8, '周敏', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'MORNING', '13800000015', '', 0, 1),
  (9, '马超', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'EVENING', '13800000024', '', 0, 1),
  (10, '郭静', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'EVENING', '13800000025', '', 0, 1),
  (11, '何勇', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'NIGHT', '13800000026', '', 0, 1),
  (12, '高敏', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'NIGHT', '13800000027', '', 0, 1),
  (1, '张建国', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'MORNING', '13800000003', '', 0, 1),
  (2, '刘强', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'MORNING', '13800000004', '', 0, 1),
  (3, '陈刚', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'EVENING', '13800000005', '', 0, 1),
  (4, '王海', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'EVENING', '13800000011', '', 0, 1),
  (5, '李娜', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'NIGHT', '13800000012', '', 0, 1),
  (6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'NIGHT', '13800000013', '', 0, 1),
  (7, '孙涛', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'MORNING', '13800000014', '', 0, 1),
  (8, '周敏', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'MORNING', '13800000015', '', 0, 1),
  (9, '马超', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'EVENING', '13800000024', '', 0, 1),
  (10, '郭静', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'EVENING', '13800000025', '', 0, 1),
  (11, '何勇', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'NIGHT', '13800000026', '', 0, 1),
  (12, '高敏', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'NIGHT', '13800000027', '', 0, 1),
  (1, '张建国', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'MORNING', '13800000003', '', 0, 1),
  (2, '刘强', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'MORNING', '13800000004', '', 0, 1),
  (3, '陈刚', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'EVENING', '13800000005', '', 0, 1),
  (4, '王海', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'EVENING', '13800000011', '', 0, 1),
  (5, '李娜', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'NIGHT', '13800000012', '', 0, 1),
  (6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'NIGHT', '13800000013', '', 0, 1);

-- 楼栋责任维修人员（新增字典类型 building_worker）
INSERT INTO sys_dict (dict_type, dict_key, dict_value, sort_no) VALUES
  ('building_worker', 'B1', '1', 1),
  ('building_worker', 'B2', '2', 2),
  ('building_worker', 'B3', '3', 3),
  ('building_worker', 'B4', '4', 4),
  ('building_worker', 'B5', '5', 5),
  ('building_worker', 'B6', '6', 6),
  ('building_worker', 'B7', '7', 7),
  ('building_worker', 'B8', '8', 8),
  ('building_worker', 'B9', '9', 9),
  ('building_worker', 'B10', '10', 10),
  ('building_worker', 'B11', '11', 11),
  ('building_worker', 'B12', '12', 12),
  ('building_worker', 'B13', '1', 13),
  ('building_worker', 'B14', '2', 14),
  ('building_worker', 'B15', '3', 15),
  ('building_worker', 'B16', '4', 16),
  ('building_worker', 'B17', '5', 17),
  ('building_worker', 'B18', '6', 18),
  ('building_worker', 'B19', '7', 19),
  ('building_worker', 'B20', '8', 20),
  ('building_worker', 'B21', '9', 21),
  ('building_worker', 'B22', '10', 22),
  ('building_worker', 'B23', '11', 23),
  ('building_worker', 'B24', '12', 24),
  ('building_worker', 'B25', '1', 25),
  ('building_worker', 'B26', '2', 26),
  ('building_worker', 'B27', '3', 27),
  ('building_worker', 'B28', '4', 28),
  ('building_worker', 'B29', '5', 29),
  ('building_worker', 'B30', '6', 30),
  ('building_worker', 'B31', '7', 31),
  ('building_worker', 'B32', '8', 32),
  ('building_worker', 'B33', '9', 33),
  ('building_worker', 'B34', '10', 34),
  ('building_worker', 'B35', '11', 35);

-- ========== 设备设施台账（水/电/电梯/消防/其他） ==========
INSERT INTO equipment (code, name, category, location, brand, model, start_date, status, owner_id, owner_name, inspect_cycle, community_id) VALUES
  ('EQ-W01', '生活水泵 1#', 'WATER', 'B1 地下一层生活泵房', '格兰富', 'CR15-5', DATE_ADD(CURDATE(), INTERVAL -1500 DAY), 0, 1, '张建国', 7, 1),
  ('EQ-W02', '生活水泵 2#', 'WATER', 'B1 地下一层生活泵房', '格兰富', 'CR15-5', DATE_ADD(CURDATE(), INTERVAL -1500 DAY), 0, 1, '张建国', 7, 1),
  ('EQ-W03', '消防水泵', 'WATER', 'B1 地下一层消防泵房', '南方泵业', 'XBD5.0/20', DATE_ADD(CURDATE(), INTERVAL -1400 DAY), 0, 9, '马超', 7, 1),
  ('EQ-W04', '污水提升泵', 'WATER', '地下车库集水坑', '凯泉', 'WQ15-15', DATE_ADD(CURDATE(), INTERVAL -1200 DAY), 0, 4, '王海', 14, 1),
  ('EQ-W05', '给水总阀', 'WATER', 'B2 地下一层管井', '沪工', 'DN200', DATE_ADD(CURDATE(), INTERVAL -1800 DAY), 0, 1, '张建国', 14, 1),
  ('EQ-E01', '1# 配电房变压器', 'ELECTRIC', 'B1 地下一层配电房', '正泰', 'SCB13-800', DATE_ADD(CURDATE(), INTERVAL -1600 DAY), 0, 12, '高敏', 30, 1),
  ('EQ-E02', '2# 配电房变压器', 'ELECTRIC', 'B2 地下一层配电房', '正泰', 'SCB13-800', DATE_ADD(CURDATE(), INTERVAL -1600 DAY), 0, 12, '高敏', 30, 1),
  ('EQ-E03', '应急柴油发电机', 'ELECTRIC', 'B1 地下一层发电机房', '潍柴', 'WP6D132E200', DATE_ADD(CURDATE(), INTERVAL -1300 DAY), 0, 11, '何勇', 14, 1),
  ('EQ-E04', '低压配电柜 A', 'ELECTRIC', 'B1 地下一层配电房', '正泰', 'GGD', DATE_ADD(CURDATE(), INTERVAL -1600 DAY), 0, 12, '高敏', 30, 1),
  ('EQ-E05', '低压配电柜 B', 'ELECTRIC', 'B2 地下一层配电房', '正泰', 'GGD', DATE_ADD(CURDATE(), INTERVAL -1600 DAY), 1, 12, '高敏', 30, 1),
  ('EQ-L01', '1号楼东梯', 'ELEVATOR', 'B1 1单元', '三菱', 'LEHY-III', DATE_ADD(CURDATE(), INTERVAL -1700 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L02', '1号楼西梯', 'ELEVATOR', 'B1 2单元', '三菱', 'LEHY-III', DATE_ADD(CURDATE(), INTERVAL -1700 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L03', '2号楼电梯', 'ELEVATOR', 'B2 1单元', '日立', 'HGE', DATE_ADD(CURDATE(), INTERVAL -1500 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L04', '3号楼电梯', 'ELEVATOR', 'B3 1单元', '日立', 'HGE', DATE_ADD(CURDATE(), INTERVAL -1500 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L05', '5号楼电梯', 'ELEVATOR', 'B5 1单元', '奥的斯', 'GEN2', DATE_ADD(CURDATE(), INTERVAL -1400 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L06', '7号楼电梯', 'ELEVATOR', 'B7 1单元', '奥的斯', 'GEN2', DATE_ADD(CURDATE(), INTERVAL -1400 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L07', '9号楼电梯', 'ELEVATOR', 'B9 1单元', '通力', 'KONE MonoSpace', DATE_ADD(CURDATE(), INTERVAL -1300 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-L08', '12号楼电梯', 'ELEVATOR', 'B12 1单元', '通力', 'KONE MonoSpace', DATE_ADD(CURDATE(), INTERVAL -1300 DAY), 0, 6, '赵鹏', 15, 1),
  ('EQ-F01', '消防报警主机', 'FIRE', 'B1 一层消防控制室', '海湾', 'JB-QB-GST5000', DATE_ADD(CURDATE(), INTERVAL -1500 DAY), 0, 9, '马超', 7, 1),
  ('EQ-F02', '消防水炮', 'FIRE', 'B5 地下一层', '中消', 'ZDMS0.6/5S', DATE_ADD(CURDATE(), INTERVAL -1200 DAY), 0, 9, '马超', 30, 1),
  ('EQ-F03', '排烟风机', 'FIRE', 'B3 地下一层风机房', '上风', 'HTF-I-10', DATE_ADD(CURDATE(), INTERVAL -1300 DAY), 0, 9, '马超', 30, 1),
  ('EQ-F04', '防火卷帘', 'FIRE', '地下车库出入口', '金刚', 'FJJ-3000', DATE_ADD(CURDATE(), INTERVAL -1300 DAY), 0, 9, '马超', 30, 1),
  ('EQ-O01', '道闸系统', 'OTHER', '南门车行道', '海康威视', 'DS-TMG520', DATE_ADD(CURDATE(), INTERVAL -1000 DAY), 0, 10, '郭静', 30, 1),
  ('EQ-O02', '监控主机', 'OTHER', 'B1 一层监控中心', '海康威视', 'DS-9632N', DATE_ADD(CURDATE(), INTERVAL -1000 DAY), 0, 10, '郭静', 30, 1);

-- 巡检计划（部分已到期/临期）
INSERT INTO inspection_plan (id, equipment_id, equipment_name, check_item, frequency, next_date, owner_id, owner_name, enabled, community_id) VALUES
  (1, 1, '生活水泵 1#', '水泵运行电流、压力、异响检查', 'DAILY', DATE_ADD(CURDATE(), INTERVAL -1 DAY), 1, '张建国', 1, 1),
  (2, 2, '生活水泵 2#', '备用泵切换测试、压力检查', 'DAILY', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 1, '张建国', 1, 1),
  (3, 3, '消防水泵', '消防泵压力与电源检查', 'DAILY', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 9, '马超', 1, 1),
  (4, 4, '污水提升泵', '污水泵液位与启停检查', 'WEEKLY', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 4, '王海', 1, 1),
  (5, 5, '给水总阀', '总分阀开闭状态与渗漏', 'WEEKLY', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 1, '张建国', 1, 1),
  (6, 6, '1# 配电房变压器', '变压器温度与油位检查', 'MONTHLY', DATE_ADD(CURDATE(), INTERVAL 5 DAY), 12, '高敏', 1, 1),
  (7, 8, '应急柴油发电机', '发电机油量、电池与启动测试', 'WEEKLY', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 11, '何勇', 1, 1),
  (8, 9, '低压配电柜 A', '配电柜温度、接线端子检查', 'MONTHLY', DATE_ADD(CURDATE(), INTERVAL 6 DAY), 12, '高敏', 1, 1),
  (9, 11, '1号楼东梯', '电梯运行噪声、门机检查', 'WEEKLY', DATE_ADD(CURDATE(), INTERVAL -2 DAY), 6, '赵鹏', 1, 1),
  (10, 13, '2号楼电梯', '电梯平层与紧急报警测试', 'WEEKLY', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 6, '赵鹏', 1, 1),
  (11, 15, '5号楼电梯', '电梯轿厢照明与通风检查', 'WEEKLY', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 6, '赵鹏', 1, 1),
  (12, 19, '消防报警主机', '消防主机故障点与告警检查', 'DAILY', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 9, '马超', 1, 1),
  (13, 20, '消防水炮', '消防水炮转动与喷水试验', 'MONTHLY', DATE_ADD(CURDATE(), INTERVAL 7 DAY), 9, '马超', 1, 1),
  (14, 23, '道闸系统', '道闸起落与识别测试', 'MONTHLY', DATE_ADD(CURDATE(), INTERVAL 9 DAY), 10, '郭静', 1, 1);

-- 巡检记录
INSERT INTO inspection_record (id, plan_id, equipment_id, equipment_name, check_item, inspector_id, inspector_name, check_time, result, remark, photos, community_id) VALUES
  (1, 1, 1, '生活水泵 1#', '水泵运行电流、压力、异响检查', 1, '张建国', DATE_SUB(NOW(), INTERVAL 3 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (2, 2, 2, '生活水泵 2#', '备用泵切换测试、压力检查', 1, '张建国', DATE_SUB(NOW(), INTERVAL 10 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (3, 3, 3, '消防水泵', '消防泵压力与电源检查', 9, '马超', DATE_SUB(NOW(), INTERVAL 17 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (4, 4, 4, '污水提升泵', '污水泵液位与启停检查', 4, '王海', DATE_SUB(NOW(), INTERVAL 24 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (5, 5, 5, '给水总阀', '总分阀开闭状态与渗漏', 1, '张建国', DATE_SUB(NOW(), INTERVAL 31 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (6, 6, 6, '1# 配电房变压器', '变压器温度与油位检查', 12, '高敏', DATE_SUB(NOW(), INTERVAL 38 HOUR), '异常', '发现轻微渗水/异响，已上报并生成维保工单', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 1),
  (7, 7, 8, '应急柴油发电机', '发电机油量、电池与启动测试', 11, '何勇', DATE_SUB(NOW(), INTERVAL 45 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (8, 8, 9, '低压配电柜 A', '配电柜温度、接线端子检查', 12, '高敏', DATE_SUB(NOW(), INTERVAL 52 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (9, 9, 11, '1号楼东梯', '电梯运行噪声、门机检查', 6, '赵鹏', DATE_SUB(NOW(), INTERVAL 59 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (10, 10, 13, '2号楼电梯', '电梯平层与紧急报警测试', 6, '赵鹏', DATE_SUB(NOW(), INTERVAL 66 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (11, 11, 15, '5号楼电梯', '电梯轿厢照明与通风检查', 6, '赵鹏', DATE_SUB(NOW(), INTERVAL 73 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (12, 12, 19, '消防报警主机', '消防主机故障点与告警检查', 9, '马超', DATE_SUB(NOW(), INTERVAL 80 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (13, 13, 20, '消防水炮', '消防水炮转动与喷水试验', 9, '马超', DATE_SUB(NOW(), INTERVAL 87 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (14, 14, 23, '道闸系统', '道闸起落与识别测试', 10, '郭静', DATE_SUB(NOW(), INTERVAL 94 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (15, 1, 1, '生活水泵 1#', '水泵运行电流、压力、异响检查', 1, '张建国', DATE_SUB(NOW(), INTERVAL 101 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (16, 2, 2, '生活水泵 2#', '备用泵切换测试、压力检查', 1, '张建国', DATE_SUB(NOW(), INTERVAL 108 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (17, 3, 3, '消防水泵', '消防泵压力与电源检查', 9, '马超', DATE_SUB(NOW(), INTERVAL 115 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (18, 4, 4, '污水提升泵', '污水泵液位与启停检查', 4, '王海', DATE_SUB(NOW(), INTERVAL 122 HOUR), '异常', '发现轻微渗水/异响，已上报并生成维保工单', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 1),
  (19, 5, 5, '给水总阀', '总分阀开闭状态与渗漏', 1, '张建国', DATE_SUB(NOW(), INTERVAL 129 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (20, 6, 6, '1# 配电房变压器', '变压器温度与油位检查', 12, '高敏', DATE_SUB(NOW(), INTERVAL 136 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (21, 7, 8, '应急柴油发电机', '发电机油量、电池与启动测试', 11, '何勇', DATE_SUB(NOW(), INTERVAL 143 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (22, 8, 9, '低压配电柜 A', '配电柜温度、接线端子检查', 12, '高敏', DATE_SUB(NOW(), INTERVAL 150 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (23, 9, 11, '1号楼东梯', '电梯运行噪声、门机检查', 6, '赵鹏', DATE_SUB(NOW(), INTERVAL 157 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (24, 10, 13, '2号楼电梯', '电梯平层与紧急报警测试', 6, '赵鹏', DATE_SUB(NOW(), INTERVAL 164 HOUR), '异常', '发现轻微渗水/异响，已上报并生成维保工单', '["assets/images/photos/water-1.svg","assets/images/photos/water-2.svg"]', 1),
  (25, 11, 15, '5号楼电梯', '电梯轿厢照明与通风检查', 6, '赵鹏', DATE_SUB(NOW(), INTERVAL 171 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (26, 12, 19, '消防报警主机', '消防主机故障点与告警检查', 9, '马超', DATE_SUB(NOW(), INTERVAL 178 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (27, 13, 20, '消防水炮', '消防水炮转动与喷水试验', 9, '马超', DATE_SUB(NOW(), INTERVAL 185 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1),
  (28, 14, 23, '道闸系统', '道闸起落与识别测试', 10, '郭静', DATE_SUB(NOW(), INTERVAL 192 HOUR), '正常', '运行正常，各项参数在允许范围内', '[]', 1);

-- ========== 消防设施与检查 ==========
INSERT INTO fire_facility (id, code, name, category, location, quantity, expire_date, last_check_date, status, remark, community_id) VALUES
  (1, 'FF-001', '1号楼大厅灭火器', '灭火器', '1号楼大厅', 12, DATE_ADD(CURDATE(), INTERVAL 120 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '正常', '', 1),
  (2, 'FF-002', '2号楼大厅消火栓', '消火栓', '2号楼大厅', 6, DATE_ADD(CURDATE(), INTERVAL 137 DAY), DATE_SUB(CURDATE(), INTERVAL 2 DAY), '正常', '', 1),
  (3, 'FF-003', '3号楼大厅喷淋', '喷淋', '3号楼大厅', 40, DATE_ADD(CURDATE(), INTERVAL 154 DAY), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '正常', '', 1),
  (4, 'FF-004', '5号楼大厅烟感', '烟感', '5号楼大厅', 8, DATE_ADD(CURDATE(), INTERVAL -4 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY), '过期', '', 1),
  (5, 'FF-005', '7号楼大厅应急照明', '应急照明', '7号楼大厅', 10, DATE_ADD(CURDATE(), INTERVAL 188 DAY), DATE_SUB(CURDATE(), INTERVAL 5 DAY), '正常', '', 1),
  (6, 'FF-006', '9号楼大厅灭火器', '灭火器', '9号楼大厅', 12, DATE_ADD(CURDATE(), INTERVAL 205 DAY), DATE_SUB(CURDATE(), INTERVAL 6 DAY), '正常', '', 1),
  (7, 'FF-007', '12号楼大厅消火栓', '消火栓', '12号楼大厅', 6, DATE_ADD(CURDATE(), INTERVAL 222 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '正常', '', 1),
  (8, 'FF-008', '地下车库A区喷淋', '喷淋', '地下车库A区', 40, DATE_ADD(CURDATE(), INTERVAL 11 DAY), DATE_SUB(CURDATE(), INTERVAL 2 DAY), '临期', '', 1),
  (9, 'FF-009', '地下车库B区烟感', '烟感', '地下车库B区', 8, DATE_ADD(CURDATE(), INTERVAL 256 DAY), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '正常', '', 1),
  (10, 'FF-010', '中心花园应急照明', '应急照明', '中心花园', 10, DATE_ADD(CURDATE(), INTERVAL 273 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY), '正常', '', 1),
  (11, 'FF-011', '物业服务中心灭火器', '灭火器', '物业服务中心', 12, DATE_ADD(CURDATE(), INTERVAL 290 DAY), DATE_SUB(CURDATE(), INTERVAL 5 DAY), '正常', '', 1),
  (12, 'FF-012', '配电房消火栓', '消火栓', '配电房', 6, DATE_ADD(CURDATE(), INTERVAL 23 DAY), DATE_SUB(CURDATE(), INTERVAL 6 DAY), '临期', '', 1),
  (13, 'FF-013', '消防泵房喷淋', '喷淋', '消防泵房', 40, DATE_ADD(CURDATE(), INTERVAL 324 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '正常', '', 1),
  (14, 'FF-014', '楼道公共区烟感', '烟感', '楼道公共区', 8, DATE_ADD(CURDATE(), INTERVAL 341 DAY), DATE_SUB(CURDATE(), INTERVAL 2 DAY), '正常', '', 1),
  (15, 'FF-015', '儿童乐园应急照明', '应急照明', '儿童乐园', 10, DATE_ADD(CURDATE(), INTERVAL 28 DAY), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '临期', '', 1),
  (16, 'FF-016', '北门门岗灭火器', '灭火器', '北门门岗', 12, DATE_ADD(CURDATE(), INTERVAL 375 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY), '正常', '', 1);

INSERT INTO fire_check (id, facility_id, facility_name, checker_name, check_time, result, remark, community_id) VALUES
  (1, 1, '1号楼大厅灭火器', '吴国庆', DATE_SUB(NOW(), INTERVAL 2 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (2, 2, '2号楼大厅消火栓', '马超', DATE_SUB(NOW(), INTERVAL 13 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (3, 3, '3号楼大厅喷淋', '马超', DATE_SUB(NOW(), INTERVAL 24 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (4, 4, '5号楼大厅烟感', '吴国庆', DATE_SUB(NOW(), INTERVAL 35 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (5, 5, '7号楼大厅应急照明', '马超', DATE_SUB(NOW(), INTERVAL 46 HOUR), '异常', '干粉压力不足，已申请更换', 1),
  (6, 6, '9号楼大厅灭火器', '马超', DATE_SUB(NOW(), INTERVAL 57 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (7, 7, '12号楼大厅消火栓', '吴国庆', DATE_SUB(NOW(), INTERVAL 68 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (8, 8, '地下车库A区喷淋', '马超', DATE_SUB(NOW(), INTERVAL 79 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (9, 9, '地下车库B区烟感', '马超', DATE_SUB(NOW(), INTERVAL 90 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (10, 10, '中心花园应急照明', '吴国庆', DATE_SUB(NOW(), INTERVAL 101 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (11, 11, '物业服务中心灭火器', '马超', DATE_SUB(NOW(), INTERVAL 112 HOUR), '正常', '外观完好、压力正常、在有效期内', 1),
  (12, 12, '配电房消火栓', '马超', DATE_SUB(NOW(), INTERVAL 123 HOUR), '正常', '外观完好、压力正常、在有效期内', 1);

-- ========== 电梯年检与维保 ==========
INSERT INTO elevator_check (id, elevator_code, building, brand, maintenance_unit, last_check_date, next_check_date, next_maintenance_date, status, remark, community_id) VALUES
  (1, '1号楼东梯', 'B1', '三菱', '九江日立电梯维保有限公司', DATE_ADD(CURDATE(), INTERVAL -340 DAY), DATE_ADD(CURDATE(), INTERVAL 14 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), '临期', '', 1),
  (2, '1号楼西梯', 'B1', '三菱', '九江日立电梯维保有限公司', DATE_ADD(CURDATE(), INTERVAL -330 DAY), DATE_ADD(CURDATE(), INTERVAL 24 DAY), DATE_ADD(CURDATE(), INTERVAL 9 DAY), '临期', '', 1),
  (3, '2号楼电梯', 'B2', '日立', '九江日立电梯维保有限公司', DATE_ADD(CURDATE(), INTERVAL -350 DAY), DATE_ADD(CURDATE(), INTERVAL -3 DAY), DATE_ADD(CURDATE(), INTERVAL 4 DAY), '超期', '年检已超期，请立即联系维保单位', 1),
  (4, '3号楼电梯', 'B3', '日立', '九江日立电梯维保有限公司', DATE_ADD(CURDATE(), INTERVAL -300 DAY), DATE_ADD(CURDATE(), INTERVAL 72 DAY), DATE_ADD(CURDATE(), INTERVAL 12 DAY), '正常', '', 1),
  (5, '5号楼电梯', 'B5', '奥的斯', '江西奥的斯电梯服务有限公司', DATE_ADD(CURDATE(), INTERVAL -280 DAY), DATE_ADD(CURDATE(), INTERVAL 110 DAY), DATE_ADD(CURDATE(), INTERVAL 15 DAY), '正常', '', 1),
  (6, '7号楼电梯', 'B7', '奥的斯', '江西奥的斯电梯服务有限公司', DATE_ADD(CURDATE(), INTERVAL -260 DAY), DATE_ADD(CURDATE(), INTERVAL 160 DAY), DATE_ADD(CURDATE(), INTERVAL 18 DAY), '正常', '', 1),
  (7, '9号楼电梯', 'B9', '通力', '通力电梯有限公司南昌分公司', DATE_ADD(CURDATE(), INTERVAL -200 DAY), DATE_ADD(CURDATE(), INTERVAL 21 DAY), DATE_ADD(CURDATE(), INTERVAL 8 DAY), '临期', '', 1),
  (8, '12号楼电梯', 'B12', '通力', '通力电梯有限公司南昌分公司', DATE_ADD(CURDATE(), INTERVAL -180 DAY), DATE_ADD(CURDATE(), INTERVAL 220 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), '正常', '', 1);

-- ========== 设备维保/维修工单 ==========
INSERT INTO maintenance_order (id, order_no, equipment_id, equipment_name, title, fault_desc, priority, status, assignee_id, assignee_name, plan_date, finished_at, result, community_id, created_at) VALUES
  (1, 'MO202612001', 11, '1号楼东梯', '1号楼东梯异响排查', '电梯运行至 5 层时出现异响，需检查导轨与门机。', 1, 1, 6, '张建国', DATE_ADD(CURDATE(), INTERVAL -1 DAY), NULL, '已上门检查，导轨润滑不足，已处理', 1, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
  (2, 'MO202612002', 1, '生活水泵 1#', '生活水泵 1# 轴承保养', '水泵运行噪音偏大，计划更换轴承并加注润滑脂。', 0, 2, 1, '张建国', DATE_ADD(CURDATE(), INTERVAL 0 DAY), NOW() - INTERVAL 8 HOUR, '更换轴承并试运行 30 分钟，压力正常', 1, DATE_SUB(NOW(), INTERVAL 14 HOUR)),
  (3, 'MO202612003', 13, '2号楼电梯', '2号楼电梯年检超期整改', '电梯年检已超期，需立即预约年检并提交整改报告。', 2, 0, 6, '赵鹏', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, '', 1, DATE_SUB(NOW(), INTERVAL 23 HOUR)),
  (4, 'MO202612004', 20, '消防水炮', '消防水炮转动卡顿', '消防水炮水平转动卡顿，需检查传动机构。', 1, 0, 9, '马超', DATE_ADD(CURDATE(), INTERVAL 2 DAY), NULL, '', 1, DATE_SUB(NOW(), INTERVAL 32 HOUR)),
  (5, 'MO202612005', 10, '低压配电柜 B', '低压配电柜 B 温度偏高', '巡检发现配电柜 B 温度 68℃，超过告警阈值。', 2, 1, 12, '高敏', DATE_ADD(CURDATE(), INTERVAL 0 DAY), NULL, '正在排查负载与散热风扇', 1, DATE_SUB(NOW(), INTERVAL 41 HOUR)),
  (6, 'MO202612006', 23, '道闸系统', '道闸识别偶发失败', '南门道闸对部分新能源车牌识别失败。', 0, 2, 10, '郭静', DATE_ADD(CURDATE(), INTERVAL -3 DAY), NOW() - INTERVAL 32 HOUR, '已升级识别算法并校准摄像头', 1, DATE_SUB(NOW(), INTERVAL 50 HOUR)),
  (7, 'MO202612007', 21, '排烟风机', '排烟风机皮带更换', '排烟风机皮带磨损，计划更换。', 0, 2, 9, '马超', DATE_ADD(CURDATE(), INTERVAL -2 DAY), NOW() - INTERVAL 38 HOUR, '已更换皮带并试运行正常', 1, DATE_SUB(NOW(), INTERVAL 59 HOUR)),
  (8, 'MO202612008', 19, '消防报警主机', '消防报警主机故障点排查', '主机显示 2 个烟感故障点，需现场排查。', 1, 0, 9, '马超', DATE_ADD(CURDATE(), INTERVAL 3 DAY), NULL, '', 1, DATE_SUB(NOW(), INTERVAL 68 HOUR));

-- ========== 保安：排班 / 巡逻 / 访客 / 事件 ==========
INSERT INTO security_shift (date, shift, staff_id, staff_name, post, phone, community_id) VALUES
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'MORNING', 1, '赵铁柱', '南门岗', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'EVENING', 2, '孙立', '北门岗', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'NIGHT', 3, '周保国', '监控中心', '13900001003', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'MORNING', 2, '孙立', '南门岗', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'EVENING', 3, '周保国', '北门岗', '13900001003', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'NIGHT', 1, '赵铁柱', '监控中心', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'MORNING', 3, '周保国', '南门岗', '13900001003', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'EVENING', 1, '赵铁柱', '北门岗', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'NIGHT', 2, '孙立', '监控中心', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'MORNING', 1, '赵铁柱', '南门岗', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'EVENING', 2, '孙立', '北门岗', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'NIGHT', 3, '周保国', '监控中心', '13900001003', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'MORNING', 2, '孙立', '南门岗', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'EVENING', 3, '周保国', '北门岗', '13900001003', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'NIGHT', 1, '赵铁柱', '监控中心', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'MORNING', 3, '周保国', '南门岗', '13900001003', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'EVENING', 1, '赵铁柱', '北门岗', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'NIGHT', 2, '孙立', '监控中心', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'MORNING', 1, '赵铁柱', '南门岗', '13900001001', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'EVENING', 2, '孙立', '北门岗', '13900001002', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'NIGHT', 3, '周保国', '监控中心', '13900001003', 1);

INSERT INTO patrol_point (id, name, location, area, sort_no, enabled, community_id) VALUES
  (1, '南门门岗', '南门出入口', 'A区', 1, 1, 1),
  (2, '北门门岗', '北门出入口', 'C区', 2, 1, 1),
  (3, '1号楼大厅', '1号楼一层', 'A区', 3, 1, 1),
  (4, '地下车库入口', '地下车库坡道', 'B区', 4, 1, 1),
  (5, '中心花园', '小区中心绿地', 'B区', 5, 1, 1),
  (6, '配电房', 'B1 地下一层', 'A区', 6, 1, 1),
  (7, '消防泵房', 'B1 地下一层', 'A区', 7, 1, 1),
  (8, '东侧围墙', '小区东侧围栏', 'C区', 8, 1, 1);

INSERT INTO patrol_record (id, point_id, point_name, guard_id, guard_name, patrol_time, status, remark, photos, community_id) VALUES
  (1, 1, '南门门岗', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 1 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (2, 2, '北门门岗', 2, '孙立', DATE_SUB(NOW(), INTERVAL 3 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (3, 3, '1号楼大厅', 3, '周保国', DATE_SUB(NOW(), INTERVAL 5 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (4, 4, '地下车库入口', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 7 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (5, 5, '中心花园', 2, '孙立', DATE_SUB(NOW(), INTERVAL 9 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (6, 6, '配电房', 3, '周保国', DATE_SUB(NOW(), INTERVAL 11 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (7, 7, '消防泵房', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 13 HOUR), '异常', '发现消防通道被车辆占用，已联系车主挪车并上报', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (8, 8, '东侧围墙', 2, '孙立', DATE_SUB(NOW(), INTERVAL 15 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (9, 1, '南门门岗', 3, '周保国', DATE_SUB(NOW(), INTERVAL 17 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (10, 2, '北门门岗', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 19 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (11, 3, '1号楼大厅', 2, '孙立', DATE_SUB(NOW(), INTERVAL 21 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (12, 4, '地下车库入口', 3, '周保国', DATE_SUB(NOW(), INTERVAL 23 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (13, 5, '中心花园', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 25 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (14, 6, '配电房', 2, '孙立', DATE_SUB(NOW(), INTERVAL 27 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (15, 7, '消防泵房', 3, '周保国', DATE_SUB(NOW(), INTERVAL 29 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (16, 8, '东侧围墙', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 31 HOUR), '异常', '发现消防通道被车辆占用，已联系车主挪车并上报', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (17, 1, '南门门岗', 2, '孙立', DATE_SUB(NOW(), INTERVAL 33 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (18, 2, '北门门岗', 3, '周保国', DATE_SUB(NOW(), INTERVAL 35 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (19, 3, '1号楼大厅', 1, '赵铁柱', DATE_SUB(NOW(), INTERVAL 37 HOUR), '正常', '巡逻正常，设施完好', '[]', 1),
  (20, 4, '地下车库入口', 2, '孙立', DATE_SUB(NOW(), INTERVAL 39 HOUR), '正常', '巡逻正常，设施完好', '[]', 1);

INSERT INTO visitor (id, visitor_name, phone, reason, owner_name, owner_room, plate_no, visit_time, leave_time, status, handler, remark, community_id) VALUES
  (1, '陈先生', '13712345601', '探访亲友', '李明', '2栋3单元1202', '赣G·8K521', DATE_ADD(NOW(), INTERVAL -1 HOUR), NULL, '已离开', '赵铁柱', '登记后由业主确认放行', 1),
  (2, '王女士', '13712345602', '家政保洁', '刘洋', '1栋2单元0805', '', DATE_ADD(NOW(), INTERVAL 0 HOUR), NULL, '在访', '孙立', '携带保洁工具', 1),
  (3, '顺丰快递员', '13712345603', '快递配送', '陈静', '4栋1单元1503', '赣G·D3321', DATE_ADD(NOW(), INTERVAL 0 HOUR), NULL, '在访', '孙立', '快件放至门岗', 1),
  (4, '李师傅', '13712345604', '家电维修', '赵磊', '3栋2单元0601', '赣G·5A901', DATE_ADD(NOW(), INTERVAL -2 HOUR), DATE_ADD(NOW(), INTERVAL -1 HOUR), '已离开', '赵铁柱', '业主预约上门维修', 1),
  (5, '张先生', '13712345605', '装修量房', '孙丽', '5栋1单元0902', '赣G·3M156', DATE_ADD(NOW(), INTERVAL -3 HOUR), NULL, '已离开', '周保国', '装修公司人员', 1),
  (6, '刘女士', '13712345606', '探访父母', '周杰', '6栋2单元1201', '', DATE_ADD(NOW(), INTERVAL 1 HOUR), NULL, '在访', '孙立', '', 1),
  (7, '房产中介', '13712345607', '带看房源', '吴敏', '7栋1单元0803', '赣G·9Q778', DATE_ADD(NOW(), INTERVAL -4 HOUR), NULL, '已婉拒', '赵铁柱', '未联系到业主，婉拒进入', 1),
  (8, '外卖骑手', '13712345608', '外卖配送', '郑强', '8栋2单元1601', '赣G·E2210', DATE_ADD(NOW(), INTERVAL 0 HOUR), NULL, '在访', '周保国', '由骑手送至门岗自取', 1);

INSERT INTO security_event (id, title, type, level, location, description, reporter, status, handler, result, created_at, handled_at, community_id) VALUES
  (1, '地下车库消防通道被占用', '车辆', '一般', '地下车库A区', '一辆临停车占用消防通道约 2 小时，已联系车主驶离。', '孙立', 2, '赵铁柱', '已联系车主挪车，现场恢复畅通', DATE_ADD(NOW(), INTERVAL -20 HOUR), DATE_ADD(NOW(), INTERVAL -19 HOUR), 1),
  (2, '3号楼电梯困人求助', '设施', '紧急', '3号楼1单元', '电梯停在 7 层与 8 层之间，轿厢内 2 人，已通知维保。', '周保国', 2, '赵铁柱', '维保单位 15 分钟内到场，被困人员安全救出', DATE_ADD(NOW(), INTERVAL -30 HOUR), DATE_ADD(NOW(), INTERVAL -29 HOUR), 1),
  (3, '可疑人员尾随进入', '可疑人员', '一般', '南门', '一名陌生男子尾随业主进入小区，安保已上前盘问。', '孙立', 2, '孙立', '核实为快递代送人员，已登记后放行', DATE_ADD(NOW(), INTERVAL -8 HOUR), DATE_ADD(NOW(), INTERVAL -7 HOUR), 1),
  (4, '业主间停车位纠纷', '纠纷', '一般', '地下车库B区', '两位业主因车位占用发生争执，已现场调解。', '赵铁柱', 1, '赵铁柱', '', DATE_ADD(NOW(), INTERVAL -2 HOUR), NULL, 1),
  (5, '北门道闸杆被撞弯', '设施', '一般', '北门车行道', '一辆货车倒车时撞弯道闸杆，已拍照留证。', '周保国', 0, '', '', DATE_ADD(NOW(), INTERVAL -1 HOUR), NULL, 1),
  (6, '1号楼大厅烟感报警', '火情', '紧急', '1号楼大厅', '烟感探测器报警，现场有焦糊味，已通知消防与维修。', '赵铁柱', 0, '', '', DATE_ADD(NOW(), INTERVAL 0.2 HOUR), NULL, 1);

-- ========== 绿化养护 ==========
INSERT INTO greening_area (id, name, location, area_sqm, plant_type, manager_name, status, community_id) VALUES
  (1, '中心花园', '小区中心', 1800.5, '香樟、桂花、红叶石楠', '李园', '良好', 1),
  (2, '东侧绿带', '东侧围墙沿线', 620, '麦冬、月季、紫薇', '钱芳', '良好', 1),
  (3, '西侧绿带', '西侧围墙沿线', 580, '冬青、南天竹', '李园', '一般', 1),
  (4, '1号楼前花坛', '1号楼南侧', 120, '时令花卉、茶梅', '钱芳', '良好', 1),
  (5, '5号楼草坪', '5号楼北侧', 860, '马尼拉草', '李园', '需养护', 1),
  (6, '儿童乐园周边', '儿童乐园旁', 260, '桂花、红花檵木', '钱芳', '良好', 1),
  (7, '北门景观带', '北门入口两侧', 310, '罗汉松、杜鹃', '李园', '良好', 1),
  (8, '屋顶花园', '物业服务中心天台', 150, '佛甲草、月季', '钱芳', '一般', 1);

INSERT INTO greening_task (id, title, area_id, area_name, type, plan_date, assignee_id, assignee_name, status, cycle, remark, community_id) VALUES
  (1, '中心花园香樟修剪', 1, '中心花园', '修剪', DATE_ADD(CURDATE(), INTERVAL -2 DAY), 4, '李园', 2, '月度', '', 1),
  (2, '中心花园浇水', 1, '中心花园', '浇水', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 5, '钱芳', 1, '每周', '', 1),
  (3, '东侧绿带月季施肥', 2, '东侧绿带', '施肥', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 5, '钱芳', 0, '月度', '', 1),
  (4, '西侧绿带病虫害防治', 3, '西侧绿带', '病虫害', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 4, '李园', 1, '发现即处理', '', 1),
  (5, '1号楼前花坛补种时令花卉', 4, '1号楼前花坛', '补种', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 5, '钱芳', 0, '季度', '', 1),
  (6, '5号楼草坪修剪', 5, '5号楼草坪', '修剪', DATE_ADD(CURDATE(), INTERVAL -1 DAY), 4, '李园', 2, '半月', '', 1),
  (7, '儿童乐园周边绿篱修剪', 6, '儿童乐园周边', '修剪', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 5, '钱芳', 0, '月度', '', 1),
  (8, '北门景观带浇水', 7, '北门景观带', '浇水', DATE_ADD(CURDATE(), INTERVAL 0 DAY), 4, '李园', 1, '每周', '', 1),
  (9, '屋顶花园施肥', 8, '屋顶花园', '施肥', DATE_ADD(CURDATE(), INTERVAL 4 DAY), 5, '钱芳', 0, '月度', '', 1),
  (10, '5号楼草坪补种', 5, '5号楼草坪', '补种', DATE_ADD(CURDATE(), INTERVAL -3 DAY), 4, '李园', 2, '按需', '', 1);

INSERT INTO greening_record (id, task_id, task_title, executor_id, executor_name, execute_time, result, remark, photos, community_id) VALUES
  (1, 1, '中心花园香樟修剪', 4, '李园', DATE_SUB(NOW(), INTERVAL 3 HOUR), '完成', '已按养护标准完成，现场清理完毕', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (2, 2, '中心花园浇水', 5, '钱芳', DATE_SUB(NOW(), INTERVAL 16 HOUR), '完成', '已按养护标准完成，现场清理完毕', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (3, 3, '东侧绿带月季施肥', 5, '钱芳', DATE_SUB(NOW(), INTERVAL 29 HOUR), '完成', '已按养护标准完成，现场清理完毕', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (4, 4, '西侧绿带病虫害防治', 4, '李园', DATE_SUB(NOW(), INTERVAL 42 HOUR), '完成', '已按养护标准完成，现场清理完毕', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (5, 5, '1号楼前花坛补种时令花卉', 5, '钱芳', DATE_SUB(NOW(), INTERVAL 55 HOUR), '完成', '已按养护标准完成，现场清理完毕', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1),
  (6, 6, '5号楼草坪修剪', 4, '李园', DATE_SUB(NOW(), INTERVAL 68 HOUR), '完成', '已按养护标准完成，现场清理完毕', '["assets/images/photos/public-1.svg","assets/images/photos/public-2.svg"]', 1);

-- ========== 业主档案：家庭成员 / 宠物 / 变更记录 ==========
INSERT INTO owner_member (id, owner_id, name, relation, phone, id_last4, move_in_date, is_tenant, community_id) VALUES
  (1, 1, '成员1', '子女', '13720000131', '4037', DATE_SUB(CURDATE(), INTERVAL 35 DAY), 0, 1),
  (2, 2, '成员2', '租户', '13720000262', '4074', DATE_SUB(CURDATE(), INTERVAL 40 DAY), 1, 1),
  (3, 3, '成员3', '租户', '13720000393', '4111', DATE_SUB(CURDATE(), INTERVAL 45 DAY), 0, 1),
  (4, 4, '成员4', '租户', '13720000524', '4148', DATE_SUB(CURDATE(), INTERVAL 50 DAY), 1, 1),
  (5, 5, '成员5', '子女', '13720000655', '4185', DATE_SUB(CURDATE(), INTERVAL 55 DAY), 0, 1),
  (6, 6, '成员6', '租户', '13720000786', '4222', DATE_SUB(CURDATE(), INTERVAL 60 DAY), 1, 1),
  (7, 7, '成员7', '租户', '13720000917', '4259', DATE_SUB(CURDATE(), INTERVAL 65 DAY), 0, 1),
  (8, 8, '成员8', '租户', '13720001048', '4296', DATE_SUB(CURDATE(), INTERVAL 70 DAY), 1, 1),
  (9, 9, '成员9', '子女', '13720001179', '4333', DATE_SUB(CURDATE(), INTERVAL 75 DAY), 0, 1),
  (10, 10, '成员10', '租户', '13720001310', '4370', DATE_SUB(CURDATE(), INTERVAL 80 DAY), 1, 1),
  (11, 11, '成员11', '租户', '13720001441', '4407', DATE_SUB(CURDATE(), INTERVAL 85 DAY), 0, 1),
  (12, 12, '成员12', '租户', '13720001572', '4444', DATE_SUB(CURDATE(), INTERVAL 90 DAY), 1, 1),
  (13, 13, '成员13', '子女', '13720001703', '4481', DATE_SUB(CURDATE(), INTERVAL 95 DAY), 0, 1),
  (14, 14, '成员14', '租户', '13720001834', '4518', DATE_SUB(CURDATE(), INTERVAL 100 DAY), 1, 1),
  (15, 15, '成员15', '租户', '13720001965', '4555', DATE_SUB(CURDATE(), INTERVAL 105 DAY), 0, 1),
  (16, 16, '成员16', '租户', '13720002096', '4592', DATE_SUB(CURDATE(), INTERVAL 110 DAY), 1, 1),
  (17, 17, '成员17', '子女', '13720002227', '4629', DATE_SUB(CURDATE(), INTERVAL 115 DAY), 0, 1),
  (18, 18, '成员18', '租户', '13720002358', '4666', DATE_SUB(CURDATE(), INTERVAL 120 DAY), 1, 1),
  (19, 19, '成员19', '租户', '13720002489', '4703', DATE_SUB(CURDATE(), INTERVAL 125 DAY), 0, 1),
  (20, 20, '成员20', '租户', '13720002620', '4740', DATE_SUB(CURDATE(), INTERVAL 130 DAY), 1, 1),
  (21, 21, '成员21', '子女', '13720002751', '4777', DATE_SUB(CURDATE(), INTERVAL 135 DAY), 0, 1),
  (22, 22, '成员22', '租户', '13720002882', '4814', DATE_SUB(CURDATE(), INTERVAL 140 DAY), 1, 1),
  (23, 23, '成员23', '租户', '13720003013', '4851', DATE_SUB(CURDATE(), INTERVAL 145 DAY), 0, 1),
  (24, 24, '成员24', '租户', '13720003144', '4888', DATE_SUB(CURDATE(), INTERVAL 150 DAY), 1, 1),
  (25, 25, '成员25', '子女', '13720003275', '4925', DATE_SUB(CURDATE(), INTERVAL 155 DAY), 0, 1),
  (26, 26, '成员26', '租户', '13720003406', '4962', DATE_SUB(CURDATE(), INTERVAL 160 DAY), 1, 1),
  (27, 27, '成员27', '租户', '13720003537', '4999', DATE_SUB(CURDATE(), INTERVAL 165 DAY), 0, 1),
  (28, 28, '成员28', '租户', '13720003668', '5036', DATE_SUB(CURDATE(), INTERVAL 170 DAY), 1, 1),
  (29, 29, '成员29', '子女', '13720003799', '5073', DATE_SUB(CURDATE(), INTERVAL 175 DAY), 0, 1),
  (30, 30, '成员30', '租户', '13720003930', '5110', DATE_SUB(CURDATE(), INTERVAL 180 DAY), 1, 1);

INSERT INTO owner_pet (id, owner_id, pet_type, name, breed, vaccine_date, license_no, community_id) VALUES
  (1, 1, '犬', '咪咪', '拉布拉多', DATE_SUB(CURDATE(), INTERVAL 31 DAY), 'PET-2026-001', 1),
  (2, 2, '犬', '豆豆', '泰迪', DATE_SUB(CURDATE(), INTERVAL 42 DAY), 'PET-2026-002', 1),
  (3, 3, '犬', '咪咪', '金毛', DATE_SUB(CURDATE(), INTERVAL 53 DAY), 'PET-2026-003', 1),
  (4, 4, '犬', '豆豆', '柯基', DATE_SUB(CURDATE(), INTERVAL 64 DAY), 'PET-2026-004', 1),
  (5, 5, '犬', '咪咪', '拉布拉多', DATE_SUB(CURDATE(), INTERVAL 75 DAY), 'PET-2026-005', 1),
  (6, 6, '犬', '豆豆', '泰迪', DATE_SUB(CURDATE(), INTERVAL 86 DAY), 'PET-2026-006', 1),
  (7, 7, '犬', '咪咪', '金毛', DATE_SUB(CURDATE(), INTERVAL 97 DAY), 'PET-2026-007', 1),
  (8, 8, '犬', '豆豆', '柯基', DATE_SUB(CURDATE(), INTERVAL 108 DAY), 'PET-2026-008', 1),
  (9, 9, '猫', '咪咪', '布偶', DATE_SUB(CURDATE(), INTERVAL 119 DAY), 'PET-2026-009', 1),
  (10, 10, '猫', '豆豆', '英短', DATE_SUB(CURDATE(), INTERVAL 130 DAY), 'PET-2026-010', 1);

INSERT INTO owner_change_log (id, owner_id, field_name, old_value, new_value, remark, operator, created_at, community_id) VALUES
  (1, 1, '联系电话', '13800000006', '13800000066', '业主更换手机号', '王芳', DATE_ADD(NOW(), INTERVAL -30 DAY), 1),
  (2, 3, '房屋面积', '0', '135.5', '首次建档补录面积', '王芳', DATE_ADD(NOW(), INTERVAL -20 DAY), 1),
  (3, 5, '紧急联系人', '无', '家属 139****4321', '补充紧急联系人', '王芳', DATE_ADD(NOW(), INTERVAL -18 DAY), 1),
  (4, 8, '入住状态', '在住', '在住', '核实房产信息', '王芳', DATE_ADD(NOW(), INTERVAL -12 DAY), 1),
  (5, 14, '房号', '14栋1单元0501', '14栋1单元0502', '房号录入更正', '王芳', DATE_ADD(NOW(), INTERVAL -9 DAY), 1),
  (6, 22, '产权人', '成员22', '成员22（已过户）', '二手房过户登记', '王芳', DATE_ADD(NOW(), INTERVAL -6 DAY), 1),
  (7, 30, '联系电话', '13700000030', '13700000031', '租户更换联系方式', '王芳', DATE_ADD(NOW(), INTERVAL -3 DAY), 1),
  (8, 41, '房屋面积', '96.5', '98.2', '实测面积补录', '王芳', DATE_ADD(NOW(), INTERVAL -1 DAY), 1);

-- ========== 车位 / 车辆 / 出入记录 ==========
INSERT INTO parking_space (id, code, area, type, status, plate_no, owner_name, community_id) VALUES
  (1, 'A-001', '地下车库A区', '地下', '已绑定', '赣G·0037A', '赵磊', 1),
  (2, 'A-002', '地下车库A区', '地下', '已绑定', '赣G·0074M', '吴敏', 1),
  (3, 'A-003', '地下车库A区', '地下', '已绑定', '赣G·0111Q', '冯磊', 1),
  (4, 'A-004', '地下车库A区', '地下', '已绑定', '赣G·0148D', '刘秀英', 1),
  (5, 'A-005', '地下车库A区', '地下', '已绑定', '赣G·0185K', '韩静', 1),
  (6, 'A-006', '地下车库A区', '地上', '已绑定', '赣G·0222A', '杨敏', 1),
  (7, 'A-007', '地下车库A区', '地下', '已绑定', '赣G·0259M', '冯娜', 1),
  (8, 'A-008', '地下车库A区', '地下', '已绑定', '赣G·0296Q', '赵芳', 1),
  (9, 'A-009', '地下车库A区', '地下', '已绑定', '赣G·0333D', '董伟', 1),
  (10, 'A-010', '地下车库A区', '地下', '已绑定', '赣G·0370K', '吴嘉怡', 1),
  (11, 'A-011', '地下车库A区', '地下', '已绑定', '赣G·0407A', '程晨曦', 1),
  (12, 'A-012', '地下车库A区', '地上', '已绑定', '赣G·0444M', '孙子墨', 1),
  (13, 'A-013', '地下车库A区', '地下', '已绑定', '赣G·0481Q', '袁佳琪', 1),
  (14, 'A-014', '地下车库A区', '地下', '已绑定', '赣G·0518D', '朱宇轩', 1),
  (15, 'A-015', '地下车库A区', '地下', '已绑定', '赣G·0555K', '许诗涵', 1),
  (16, 'A-016', '地下车库A区', '地下', '已绑定', '赣G·0592A', '林一鸣', 1),
  (17, 'A-017', '地下车库A区', '地下', '空闲', '', '', 1),
  (18, 'A-018', '地下车库A区', '地上', '空闲', '', '', 1),
  (19, 'B-001', '地下车库B区', '地下', '空闲', '', '', 1),
  (20, 'B-002', '地下车库B区', '地下', '空闲', '', '', 1),
  (21, 'B-003', '地下车库B区', '地下', '空闲', '', '', 1),
  (22, 'B-004', '地下车库B区', '地下', '维修', '', '', 1),
  (23, 'B-005', '地下车库B区', '地下', '空闲', '', '', 1),
  (24, 'B-006', '地下车库B区', '地上', '空闲', '', '', 1),
  (25, 'B-007', '地下车库B区', '地下', '空闲', '', '', 1),
  (26, 'B-008', '地下车库B区', '地下', '空闲', '', '', 1),
  (27, 'B-009', '地下车库B区', '地下', '空闲', '', '', 1),
  (28, 'B-010', '地下车库B区', '地下', '空闲', '', '', 1),
  (29, 'B-011', '地下车库B区', '地下', '空闲', '', '', 1),
  (30, 'B-012', '地下车库B区', '地上', '空闲', '', '', 1),
  (31, 'B-013', '地下车库B区', '地下', '空闲', '', '', 1),
  (32, 'B-014', '地下车库B区', '地下', '空闲', '', '', 1),
  (33, 'B-015', '地下车库B区', '地下', '维修', '', '', 1),
  (34, 'B-016', '地下车库B区', '地下', '空闲', '', '', 1),
  (35, 'B-017', '地下车库B区', '地下', '空闲', '', '', 1),
  (36, 'B-018', '地下车库B区', '地上', '空闲', '', '', 1);

INSERT INTO vehicle (id, plate_no, owner_id, owner_name, type, space_code, phone, valid_until, status, community_id) VALUES
  (1, '赣G·0077A', 6, '周杰', '月租', 'A-002', '13800000017', DATE_ADD(CURDATE(), INTERVAL 100 DAY), '正常', 1),
  (2, '赣G·0154M', 11, '许静', '月租', 'A-003', '13800000022', DATE_ADD(CURDATE(), INTERVAL 9 DAY), '即将到期', 1),
  (3, '赣G·0231Q', 16, '韩静', '月租', 'A-004', '13910000411', DATE_ADD(CURDATE(), INTERVAL 120 DAY), '正常', 1),
  (4, '赣G·0308D', 21, '罗思远', '月租', 'A-005', '13910001096', DATE_ADD(CURDATE(), INTERVAL 130 DAY), '正常', 1),
  (5, '赣G·0385F', 26, '高涛', '月租', 'A-006', '13910001781', DATE_ADD(CURDATE(), INTERVAL 24 DAY), '即将到期', 1),
  (6, '赣G·0462K', 31, '吴嘉怡', '月租', 'A-007', '13910002466', DATE_ADD(CURDATE(), INTERVAL 150 DAY), '正常', 1),
  (7, '赣G·0539A', 36, '陈玉兰', '月租', 'A-008', '13910003151', DATE_ADD(CURDATE(), INTERVAL 160 DAY), '正常', 1),
  (8, '赣G·0616M', 41, '吕勇', '月租', 'A-009', '13910003836', DATE_ADD(CURDATE(), INTERVAL -6 DAY), '已过期', 1),
  (9, '赣G·0693Q', 46, '许诗涵', '月租', 'A-010', '13910004521', DATE_ADD(CURDATE(), INTERVAL 180 DAY), '正常', 1),
  (10, '赣G·0770D', 51, '萧刚', '月租', 'A-011', '13910005206', DATE_ADD(CURDATE(), INTERVAL 190 DAY), '正常', 1),
  (11, '赣G·0847F', 56, '韩静', '月租', 'A-012', '13910005891', DATE_ADD(CURDATE(), INTERVAL 200 DAY), '正常', 1),
  (12, '赣G·0924K', 1, '李明', '月租', 'A-013', '13800000006', DATE_ADD(CURDATE(), INTERVAL 210 DAY), '正常', 1),
  (13, '赣G·1001A', 6, '周杰', '月租', 'A-014', '13800000017', DATE_ADD(CURDATE(), INTERVAL -12 DAY), '已过期', 1),
  (14, '赣G·1078M', 11, '许静', '月租', 'A-015', '13800000022', DATE_ADD(CURDATE(), INTERVAL 230 DAY), '正常', 1),
  (15, '赣G·1155Q', 16, '韩静', '月租', 'A-016', '13910000411', DATE_ADD(CURDATE(), INTERVAL 240 DAY), '正常', 1),
  (16, '赣G·1232D', 21, '罗思远', '月租', 'A-017', '13910001096', DATE_ADD(CURDATE(), INTERVAL 250 DAY), '正常', 1),
  (17, '赣G·1309F', 26, '高涛', '临停', '', '13910001781', NULL, '即将到期', 1),
  (18, '赣G·1386K', 31, '吴嘉怡', '临停', '', '13910002466', NULL, '正常', 1),
  (19, '赣G·1463A', 36, '陈玉兰', '临停', '', '13910003151', NULL, '正常', 1),
  (20, '赣G·1540M', 41, '吕勇', '访客', '', '13910003836', NULL, '黑名单', 1),
  (21, '赣G·1617Q', 46, '许诗涵', '访客', '', '13910004521', NULL, '正常', 1),
  (22, '赣G·1694D', 51, '萧刚', '访客', '', '13910005206', NULL, '正常', 1);

INSERT INTO vehicle_access_log (id, plate_no, access_time, direction, gate, way, fee, remark, operator, community_id) VALUES
  (1, '赣G·0154M', DATE_SUB(NOW(), INTERVAL 47 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (2, '赣G·0231Q', DATE_SUB(NOW(), INTERVAL 94 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (3, '赣G·0308D', DATE_SUB(NOW(), INTERVAL 141 MINUTE), 'IN', '北门', '月租自动', 0, '', '赵铁柱', 1),
  (4, '赣G·0385F', DATE_SUB(NOW(), INTERVAL 188 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (5, '赣G·0462K', DATE_SUB(NOW(), INTERVAL 235 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (6, '赣G·0539A', DATE_SUB(NOW(), INTERVAL 282 MINUTE), 'OUT', '南门', '月租自动', 0, '', '赵铁柱', 1),
  (7, '赣G·0616M', DATE_SUB(NOW(), INTERVAL 329 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (8, '赣G·0693Q', DATE_SUB(NOW(), INTERVAL 376 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (9, '赣G·0770D', DATE_SUB(NOW(), INTERVAL 423 MINUTE), 'IN', '北门', '月租自动', 0, '已核对业主授权', '赵铁柱', 1),
  (10, '赣G·0847F', DATE_SUB(NOW(), INTERVAL 470 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (11, '赣G·0924K', DATE_SUB(NOW(), INTERVAL 517 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (12, '赣G·1001A', DATE_SUB(NOW(), INTERVAL 564 MINUTE), 'OUT', '南门', '月租自动', 0, '', '赵铁柱', 1),
  (13, '赣G·1078M', DATE_SUB(NOW(), INTERVAL 611 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (14, '赣G·1155Q', DATE_SUB(NOW(), INTERVAL 658 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (15, '赣G·1232D', DATE_SUB(NOW(), INTERVAL 705 MINUTE), 'IN', '北门', '月租自动', 0, '', '赵铁柱', 1),
  (16, '赣G·1309F', DATE_SUB(NOW(), INTERVAL 752 MINUTE), 'OUT', '南门', '临停', 0, '', '孙立', 1),
  (17, '赣G·1386K', DATE_SUB(NOW(), INTERVAL 799 MINUTE), 'IN', '北门', '临停', 0, '', '孙立', 1),
  (18, '赣G·1463A', DATE_SUB(NOW(), INTERVAL 846 MINUTE), 'OUT', '南门', '临停', 10, '已核对业主授权', '赵铁柱', 1),
  (19, '赣G·1540M', DATE_SUB(NOW(), INTERVAL 893 MINUTE), 'IN', '北门', '访客登记', 0, '', '孙立', 1),
  (20, '赣G·1617Q', DATE_SUB(NOW(), INTERVAL 940 MINUTE), 'OUT', '南门', '访客登记', 0, '', '孙立', 1),
  (21, '赣G·1694D', DATE_SUB(NOW(), INTERVAL 987 MINUTE), 'IN', '北门', '访客登记', 0, '', '赵铁柱', 1),
  (22, '赣G·0077A', DATE_SUB(NOW(), INTERVAL 1034 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (23, '赣G·0154M', DATE_SUB(NOW(), INTERVAL 1081 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (24, '赣G·0231Q', DATE_SUB(NOW(), INTERVAL 1128 MINUTE), 'OUT', '南门', '月租自动', 0, '', '赵铁柱', 1),
  (25, '赣G·0308D', DATE_SUB(NOW(), INTERVAL 1175 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (26, '赣G·0385F', DATE_SUB(NOW(), INTERVAL 1222 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (27, '赣G·0462K', DATE_SUB(NOW(), INTERVAL 1269 MINUTE), 'IN', '北门', '月租自动', 0, '已核对业主授权', '赵铁柱', 1),
  (28, '赣G·0539A', DATE_SUB(NOW(), INTERVAL 1316 MINUTE), 'OUT', '南门', '月租自动', 0, '', '孙立', 1),
  (29, '赣G·0616M', DATE_SUB(NOW(), INTERVAL 1363 MINUTE), 'IN', '北门', '月租自动', 0, '', '孙立', 1),
  (30, '赣G·0693Q', DATE_SUB(NOW(), INTERVAL 1410 MINUTE), 'OUT', '南门', '月租自动', 0, '', '赵铁柱', 1);

-- 自增序列校正
ALTER TABLE sys_user AUTO_INCREMENT = 5000;
ALTER TABLE worker AUTO_INCREMENT = 5000;
ALTER TABLE owner AUTO_INCREMENT = 5000;
ALTER TABLE repair_order AUTO_INCREMENT = 5000;
ALTER TABLE repair_archive AUTO_INCREMENT = 5000;
ALTER TABLE evaluation AUTO_INCREMENT = 5000;
ALTER TABLE schedule AUTO_INCREMENT = 5000;
ALTER TABLE sys_dict AUTO_INCREMENT = 5000;
ALTER TABLE staff AUTO_INCREMENT = 5000;
ALTER TABLE staff_certificate AUTO_INCREMENT = 5000;
ALTER TABLE equipment AUTO_INCREMENT = 5000;
ALTER TABLE inspection_plan AUTO_INCREMENT = 5000;
ALTER TABLE inspection_record AUTO_INCREMENT = 5000;
ALTER TABLE fire_facility AUTO_INCREMENT = 5000;
ALTER TABLE fire_check AUTO_INCREMENT = 5000;
ALTER TABLE elevator_check AUTO_INCREMENT = 5000;
ALTER TABLE maintenance_order AUTO_INCREMENT = 5000;
ALTER TABLE security_shift AUTO_INCREMENT = 5000;
ALTER TABLE patrol_point AUTO_INCREMENT = 5000;
ALTER TABLE patrol_record AUTO_INCREMENT = 5000;
ALTER TABLE visitor AUTO_INCREMENT = 5000;
ALTER TABLE security_event AUTO_INCREMENT = 5000;
ALTER TABLE greening_area AUTO_INCREMENT = 5000;
ALTER TABLE greening_task AUTO_INCREMENT = 5000;
ALTER TABLE greening_record AUTO_INCREMENT = 5000;
ALTER TABLE owner_member AUTO_INCREMENT = 5000;
ALTER TABLE owner_pet AUTO_INCREMENT = 5000;
ALTER TABLE owner_change_log AUTO_INCREMENT = 5000;
ALTER TABLE parking_space AUTO_INCREMENT = 5000;
ALTER TABLE vehicle AUTO_INCREMENT = 5000;
ALTER TABLE vehicle_access_log AUTO_INCREMENT = 5000;

-- ===== v5 DATA END =====

-- ===== v6 PATROL SHIFT DATA =====
-- 巡逻人员排班种子：未来 7 天，每天早班 2 人（A区/B区）+ 晚班 1 人（C区）+ 夜班 1 人（全区）
TRUNCATE TABLE patrol_shift;
INSERT INTO patrol_shift (date, shift, staff_id, staff_name, area, phone, note, community_id) VALUES
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'MORNING', 1, '赵铁柱', 'A区', '13900001001', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'MORNING', 2, '孙立', 'B区', '13900001002', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'EVENING', 3, '周保国', 'C区', '13900001003', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 0 DAY), 'NIGHT', 3, '周保国', '全区', '13900001003', '夜间全区巡逻（重点：车库、消防通道）', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'MORNING', 2, '孙立', 'A区', '13900001002', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'MORNING', 3, '周保国', 'B区', '13900001003', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'EVENING', 1, '赵铁柱', 'C区', '13900001001', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'NIGHT', 1, '赵铁柱', '全区', '13900001001', '夜间全区巡逻（重点：车库、消防通道）', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'MORNING', 3, '周保国', 'A区', '13900001003', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'MORNING', 1, '赵铁柱', 'B区', '13900001001', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'EVENING', 2, '孙立', 'C区', '13900001002', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'NIGHT', 2, '孙立', '全区', '13900001002', '夜间全区巡逻（重点：车库、消防通道）', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'MORNING', 1, '赵铁柱', 'A区', '13900001001', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'MORNING', 2, '孙立', 'B区', '13900001002', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'EVENING', 3, '周保国', 'C区', '13900001003', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'NIGHT', 3, '周保国', '全区', '13900001003', '夜间全区巡逻（重点：车库、消防通道）', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'MORNING', 2, '孙立', 'A区', '13900001002', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'MORNING', 3, '周保国', 'B区', '13900001003', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'EVENING', 1, '赵铁柱', 'C区', '13900001001', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 4 DAY), 'NIGHT', 1, '赵铁柱', '全区', '13900001001', '夜间全区巡逻（重点：车库、消防通道）', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'MORNING', 3, '周保国', 'A区', '13900001003', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'MORNING', 1, '赵铁柱', 'B区', '13900001001', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'EVENING', 2, '孙立', 'C区', '13900001002', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 5 DAY), 'NIGHT', 2, '孙立', '全区', '13900001002', '夜间全区巡逻（重点：车库、消防通道）', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'MORNING', 1, '赵铁柱', 'A区', '13900001001', '南门—1号楼大厅—配电房—消防泵房', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'MORNING', 2, '孙立', 'B区', '13900001002', '地下车库入口—中心花园', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'EVENING', 3, '周保国', 'C区', '13900001003', '北门—东侧围墙', 1),
  (DATE_ADD(CURDATE(), INTERVAL 6 DAY), 'NIGHT', 3, '周保国', '全区', '13900001003', '夜间全区巡逻（重点：车库、消防通道）', 1);
ALTER TABLE patrol_shift AUTO_INCREMENT = 5000;
-- ===== v6 PATROL SHIFT DATA END =====

-- ===== v9 DATA START =====
-- ============================================================
-- v9 种子数据：小区综合治理（楼栋档案 / 物业收费 / 装修备案 / 业主议事投票）
-- 由 tools/gen-v9-seed.mjs 生成；日期均相对 CURDATE()/NOW()
-- ============================================================
SET NAMES utf8mb4;

TRUNCATE TABLE vote_ballot;
TRUNCATE TABLE vote_option;
TRUNCATE TABLE vote;
TRUNCATE TABLE renovation;
TRUNCATE TABLE fee_bill;
TRUNCATE TABLE fee_standard;
TRUNCATE TABLE building;

-- ---------- 楼栋档案（B1~B35，与前端 DICT.buildings 对齐） ----------
INSERT INTO building (id, code, name, zone, units, floors, households, area, built_year, worker_id, worker_name, grid_manager, manager_phone, status, remark, community_id) VALUES
  (1, 'B1', '1号楼', 'A区', 2, 17, 68, 6500, 2014, 1, '张建国', '周晓梅', '13900009001', 1, '', 1),
  (2, 'B2', '2号楼', 'A区', 4, 20, 160, 15200, 2015, 2, '刘强', '周晓梅', '13900009001', 1, '', 1),
  (3, 'B3', '3号楼', 'A区', 2, 23, 92, 8700, 2016, 3, '陈刚', '周晓梅', '13900009001', 1, '', 1),
  (4, 'B4', '4号楼', 'A区', 3, 26, 156, 14800, 2017, 4, '王海', '周晓梅', '13900009001', 1, '', 1),
  (5, 'B5', '5号楼', 'A区', 2, 15, 60, 5700, 2018, 5, '李娜', '周晓梅', '13900009001', 1, '', 1),
  (6, 'B6', '6号楼', 'A区', 3, 18, 108, 10300, 2019, 6, '赵鹏', '周晓梅', '13900009001', 1, '', 1),
  (7, 'B7', '7号楼', 'A区', 2, 21, 84, 8000, 2020, 7, '孙涛', '周晓梅', '13900009001', 1, '', 1),
  (8, 'B8', '8号楼', 'A区', 4, 24, 192, 18200, 2021, 8, '周敏', '周晓梅', '13900009001', 1, '', 1),
  (9, 'B9', '9号楼', 'A区', 2, 27, 108, 10300, 2013, 9, '马超', '周晓梅', '13900009001', 1, '', 1),
  (10, 'B10', '10号楼', 'A区', 3, 16, 96, 9100, 2014, 10, '郭静', '周晓梅', '13900009001', 1, '', 1),
  (11, 'B11', '11号楼', 'A区', 2, 19, 76, 7200, 2015, 11, '何勇', '周晓梅', '13900009001', 1, '', 1),
  (12, 'B12', '12号楼', 'A区', 3, 22, 132, 12500, 2016, 12, '高敏', '周晓梅', '13900009001', 1, '', 1),
  (13, 'B13', '13号楼', 'B区', 2, 25, 100, 9500, 2017, 1, '张建国', '刘文静', '13900009002', 1, '', 1),
  (14, 'B14', '14号楼', 'B区', 4, 14, 112, 10600, 2018, 2, '刘强', '刘文静', '13900009002', 1, '', 1),
  (15, 'B15', '15号楼', 'B区', 2, 17, 68, 6500, 2019, 3, '陈刚', '刘文静', '13900009002', 1, '', 1),
  (16, 'B16', '16号楼', 'B区', 3, 20, 120, 11400, 2020, 4, '王海', '刘文静', '13900009002', 1, '', 1),
  (17, 'B17', '17号楼', 'B区', 2, 23, 92, 8700, 2021, 5, '李娜', '刘文静', '13900009002', 1, '', 1),
  (18, 'B18', '18号楼', 'B区', 3, 26, 156, 14800, 2013, 6, '赵鹏', '刘文静', '13900009002', 1, '', 1),
  (19, 'B19', '19号楼', 'B区', 2, 15, 60, 5700, 2014, 7, '孙涛', '刘文静', '13900009002', 1, '', 1),
  (20, 'B20', '20号楼', 'B区', 4, 18, 144, 13700, 2015, 8, '周敏', '刘文静', '13900009002', 1, '', 1),
  (21, 'B21', '21号楼', 'B区', 2, 21, 84, 8000, 2016, 9, '马超', '刘文静', '13900009002', 1, '', 1),
  (22, 'B22', '22号楼', 'B区', 3, 24, 144, 13700, 2017, 10, '郭静', '刘文静', '13900009002', 1, '', 1),
  (23, 'B23', '23号楼', 'B区', 2, 27, 108, 10300, 2018, 11, '何勇', '刘文静', '13900009002', 1, '', 1),
  (24, 'B24', '24号楼', 'B区', 3, 16, 96, 9100, 2019, 12, '高敏', '刘文静', '13900009002', 1, '', 1),
  (25, 'B25', '25号楼', 'C区', 2, 19, 76, 7200, 2020, 1, '张建国', '陈思远', '13900009003', 1, '', 1),
  (26, 'B26', '26号楼', 'C区', 4, 22, 176, 16700, 2021, 2, '刘强', '陈思远', '13900009003', 1, '', 1),
  (27, 'B27', '27号楼', 'C区', 2, 25, 100, 9500, 2013, 3, '陈刚', '陈思远', '13900009003', 1, '', 1),
  (28, 'B28', '28号楼', 'C区', 3, 14, 84, 8000, 2014, 4, '王海', '陈思远', '13900009003', 1, '', 1),
  (29, 'B29', '29号楼', 'C区', 2, 17, 68, 6500, 2015, 5, '李娜', '陈思远', '13900009003', 1, '', 1),
  (30, 'B30', '30号楼', 'C区', 3, 20, 120, 11400, 2016, 6, '赵鹏', '陈思远', '13900009003', 1, '', 1),
  (31, 'B31', '31号楼', 'C区', 2, 23, 92, 8700, 2017, 7, '孙涛', '陈思远', '13900009003', 1, '', 1),
  (32, 'B32', '32号楼', 'C区', 4, 26, 208, 19800, 2018, 8, '周敏', '陈思远', '13900009003', 1, '', 1),
  (33, 'B33', '33号楼', 'C区', 2, 15, 60, 5700, 2019, 9, '马超', '陈思远', '13900009003', 1, '', 1),
  (34, 'B34', '34号楼', 'C区', 3, 18, 108, 10300, 2020, 10, '郭静', '陈思远', '13900009003', 1, '', 1),
  (35, 'B35', '35号楼', 'C区', 2, 21, 84, 8000, 2021, 11, '何勇', '陈思远', '13900009003', 1, '', 1);

-- ---------- 收费标准 ----------
INSERT INTO fee_standard (id, fee_type, unit_price, unit, cycle, remark, enabled, community_id) VALUES
  (1, '物业费', 1.8, '元/㎡·月', '月', '按建筑面积计收，每月一期', 1, 1),
  (2, '车位管理费', 80, '元/个·月', '月', '地下车库月租车位', 1, 1),
  (3, '水费', 3.2, '元/吨', '月', '居民生活用水', 1, 1),
  (4, '电费', 0.6, '元/度', '月', '居民生活用电', 1, 1),
  (5, '装修垃圾清运费', 200, '元/户', '次', '装修备案时一次性收取', 1, 1);

-- ---------- 物业收费账单：物业费（近 3 个月 × 60 户）+ 车位费 + 水电费 ----------
INSERT INTO fee_bill (bill_no, owner_id, owner_name, building, room, fee_type, period, amount, paid_amount, status, due_date, paid_at, pay_method, remark, community_id, created_at) VALUES
  ('PF-001-2', 1, '李明', 'B2', '2栋3单元1202', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.70, 173.70, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-001-1', 1, '李明', 'B2', '2栋3单元1202', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.70, 173.70, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-001-0', 1, '李明', 'B2', '2栋3单元1202', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.70, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-002-2', 2, '刘洋', 'B1', '1栋2单元0805', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 212.40, 212.40, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-002-1', 2, '刘洋', 'B1', '1栋2单元0805', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 212.40, 212.40, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-002-0', 2, '刘洋', 'B1', '1栋2单元0805', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 212.40, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-003-2', 3, '陈静', 'B4', '4栋1单元1503', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 243.90, 243.90, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-003-1', 3, '陈静', 'B4', '4栋1单元1503', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 243.90, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-003-0', 3, '陈静', 'B4', '4栋1单元1503', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 243.90, 243.90, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-004-2', 4, '赵磊', 'B3', '3栋2单元0601', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 158.40, 158.40, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-004-1', 4, '赵磊', 'B3', '3栋2单元0601', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 158.40, 158.40, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-004-0', 4, '赵磊', 'B3', '3栋2单元0601', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 158.40, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-005-2', 5, '孙丽', 'B5', '5栋1单元0902', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 184.14, 184.14, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-005-1', 5, '孙丽', 'B5', '5栋1单元0902', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 184.14, 184.14, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-005-0', 5, '孙丽', 'B5', '5栋1单元0902', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 184.14, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-006-2', 6, '周杰', 'B6', '6栋2单元1201', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 228.24, 228.24, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-006-1', 6, '周杰', 'B6', '6栋2单元1201', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 228.24, 228.24, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-006-0', 6, '周杰', 'B6', '6栋2单元1201', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 228.24, 228.24, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-007-2', 7, '吴敏', 'B7', '7栋1单元0803', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 198.36, 198.36, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-007-1', 7, '吴敏', 'B7', '7栋1单元0803', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 198.36, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-007-0', 7, '吴敏', 'B7', '7栋1单元0803', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 198.36, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-008-2', 8, '郑强', 'B8', '8栋2单元1601', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 166.68, 166.68, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-008-1', 8, '郑强', 'B8', '8栋2单元1601', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 166.68, 166.68, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-008-0', 8, '郑强', 'B8', '8栋2单元1601', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 166.68, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-009-2', 9, '王芳', 'B1', '1栋3单元0502', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 252.00, 252.00, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-009-1', 9, '王芳', 'B1', '1栋3单元0502', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 252.00, 252.00, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-009-0', 9, '王芳', 'B1', '1栋3单元0502', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 252.00, 252.00, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-010-2', 10, '冯磊', 'B2', '2栋1单元1803', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 179.64, 179.64, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-010-1', 10, '冯磊', 'B2', '2栋1单元1803', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 179.64, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-010-0', 10, '冯磊', 'B2', '2栋1单元1803', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 179.64, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-011-2', 11, '许静', 'B3', '3栋4单元0702', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 218.70, 218.70, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-011-1', 11, '许静', 'B3', '3栋4单元0702', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 218.70, 218.70, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-011-0', 11, '许静', 'B3', '3栋4单元0702', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 218.70, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-012-2', 12, '何军', 'B4', '4栋2单元2101', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 261.00, 261.00, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-012-1', 12, '何军', 'B4', '4栋2单元2101', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 261.00, 261.00, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-012-0', 12, '何军', 'B4', '4栋2单元2101', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 261.00, 261.00, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-013-2', 13, '刘秀英', 'B9', '9栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-013-1', 13, '刘秀英', 'B9', '9栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-013-0', 13, '刘秀英', 'B9', '9栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-014-2', 14, '徐平', 'B10', '10栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-014-1', 14, '徐平', 'B10', '10栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-014-0', 14, '徐平', 'B10', '10栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-015-2', 15, '郭俊杰', 'B11', '11栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-015-1', 15, '郭俊杰', 'B11', '11栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-015-0', 15, '郭俊杰', 'B11', '11栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-016-2', 16, '韩静', 'B12', '12栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-016-1', 16, '韩静', 'B12', '12栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-016-0', 16, '韩静', 'B12', '12栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-017-2', 17, '曹霞', 'B13', '13栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-017-1', 17, '曹霞', 'B13', '13栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-017-0', 17, '曹霞', 'B13', '13栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-018-2', 18, '彭梓萱', 'B14', '14栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-018-1', 18, '彭梓萱', 'B14', '14栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-018-0', 18, '彭梓萱', 'B14', '14栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-019-2', 19, '杨敏', 'B15', '15栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-019-1', 19, '杨敏', 'B15', '15栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-019-0', 19, '杨敏', 'B15', '15栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-020-2', 20, '胡超', 'B16', '16栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-020-1', 20, '胡超', 'B16', '16栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-020-0', 20, '胡超', 'B16', '16栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-021-2', 21, '罗思远', 'B17', '17栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-021-1', 21, '罗思远', 'B17', '17栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-021-0', 21, '罗思远', 'B17', '17栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-022-2', 22, '冯娜', 'B18', '18栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-022-1', 22, '冯娜', 'B18', '18栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-022-0', 22, '冯娜', 'B18', '18栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-023-2', 23, '邓明', 'B19', '19栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-023-1', 23, '邓明', 'B19', '19栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-023-0', 23, '邓明', 'B19', '19栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-024-2', 24, '王雨欣', 'B20', '20栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-024-1', 24, '王雨欣', 'B20', '20栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-024-0', 24, '王雨欣', 'B20', '20栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-025-2', 25, '赵芳', 'B21', '21栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-025-1', 25, '赵芳', 'B21', '21栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-025-0', 25, '赵芳', 'B21', '21栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-026-2', 26, '高涛', 'B22', '22栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-026-1', 26, '高涛', 'B22', '22栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-026-0', 26, '高涛', 'B22', '22栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-027-2', 27, '宋浩然', 'B23', '23栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-027-1', 27, '宋浩然', 'B23', '23栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-027-0', 27, '宋浩然', 'B23', '23栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-028-2', 28, '董伟', 'B24', '24栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-028-1', 28, '董伟', 'B24', '24栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-028-0', 28, '董伟', 'B24', '24栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-029-2', 29, '傅艳', 'B25', '25栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-029-1', 29, '傅艳', 'B25', '25栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-029-0', 29, '傅艳', 'B25', '25栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-030-2', 30, '张子涵', 'B26', '26栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-030-1', 30, '张子涵', 'B26', '26栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-030-0', 30, '张子涵', 'B26', '26栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-031-2', 31, '吴嘉怡', 'B27', '27栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-031-1', 31, '吴嘉怡', 'B27', '27栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-031-0', 31, '吴嘉怡', 'B27', '27栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-032-2', 32, '何娟', 'B28', '28栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-032-1', 32, '何娟', 'B28', '28栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-032-0', 32, '何娟', 'B28', '28栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-033-2', 33, '谢飞', 'B29', '29栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-033-1', 33, '谢飞', 'B29', '29栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-033-0', 33, '谢飞', 'B29', '29栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-034-2', 34, '程晨曦', 'B30', '30栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-034-1', 34, '程晨曦', 'B30', '30栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-034-0', 34, '程晨曦', 'B30', '30栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-035-2', 35, '曾杰', 'B31', '31栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-035-1', 35, '曾杰', 'B31', '31栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-035-0', 35, '曾杰', 'B31', '31栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-036-2', 36, '陈玉兰', 'B32', '32栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-036-1', 36, '陈玉兰', 'B32', '32栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-036-0', 36, '陈玉兰', 'B32', '32栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-037-2', 37, '孙子墨', 'B33', '33栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-037-1', 37, '孙子墨', 'B33', '33栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-037-0', 37, '孙子墨', 'B33', '33栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-038-2', 38, '马军', 'B34', '34栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-038-1', 38, '马军', 'B34', '34栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-038-0', 38, '马军', 'B34', '34栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-039-2', 39, '唐红', 'B35', '35栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-039-1', 39, '唐红', 'B35', '35栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-039-0', 39, '唐红', 'B35', '35栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-040-2', 40, '袁佳琪', 'B1', '1栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-040-1', 40, '袁佳琪', 'B1', '1栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-040-0', 40, '袁佳琪', 'B1', '1栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-041-2', 41, '吕勇', 'B2', '2栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-041-1', 41, '吕勇', 'B2', '2栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-041-0', 41, '吕勇', 'B2', '2栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-042-2', 42, '黄华', 'B3', '3栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-042-1', 42, '黄华', 'B3', '3栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-042-0', 42, '黄华', 'B3', '3栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-043-2', 43, '朱宇轩', 'B4', '4栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-043-1', 43, '朱宇轩', 'B4', '4栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-043-0', 43, '朱宇轩', 'B4', '4栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-044-2', 44, '梁洋', 'B5', '5栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-044-1', 44, '梁洋', 'B5', '5栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-044-0', 44, '梁洋', 'B5', '5栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-045-2', 45, '于鹏', 'B6', '6栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-045-1', 45, '于鹏', 'B6', '6栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-045-0', 45, '于鹏', 'B6', '6栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-046-2', 46, '许诗涵', 'B7', '7栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-046-1', 46, '许诗涵', 'B7', '7栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-046-0', 46, '许诗涵', 'B7', '7栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-047-2', 47, '李磊', 'B8', '8栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-047-1', 47, '李磊', 'B8', '8栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-047-0', 47, '李磊', 'B8', '8栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-048-2', 48, '周桂英', 'B9', '9栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-048-1', 48, '周桂英', 'B9', '9栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-048-0', 48, '周桂英', 'B9', '9栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-049-2', 49, '林一鸣', 'B10', '10栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-049-1', 49, '林一鸣', 'B10', '10栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-049-0', 49, '林一鸣', 'B10', '10栋1单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-050-2', 50, '郑强', 'B11', '11栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-050-1', 50, '郑强', 'B11', '11栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-050-0', 50, '郑强', 'B11', '11栋2单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-051-2', 51, '萧刚', 'B12', '12栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-051-1', 51, '萧刚', 'B12', '12栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-051-0', 51, '萧刚', 'B12', '12栋3单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 4 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-052-2', 52, '沈欣怡', 'B13', '13栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-052-1', 52, '沈欣怡', 'B13', '13栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-052-0', 52, '沈欣怡', 'B13', '13栋1单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-053-2', 53, '刘秀英', 'B14', '14栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-053-1', 53, '刘秀英', 'B14', '14栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-053-0', 53, '刘秀英', 'B14', '14栋2单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-054-2', 54, '徐平', 'B15', '15栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-054-1', 54, '徐平', 'B15', '15栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-054-0', 54, '徐平', 'B15', '15栋3单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 3 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-055-2', 55, '郭俊杰', 'B16', '16栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-055-1', 55, '郭俊杰', 'B16', '16栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 4 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-055-0', 55, '郭俊杰', 'B16', '16栋1单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-056-2', 56, '韩静', 'B17', '17栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 173.52, 173.52, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-056-1', 56, '韩静', 'B17', '17栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-056-0', 56, '韩静', 'B17', '17栋2单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 173.52, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-057-2', 57, '曹霞', 'B18', '18栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-057-1', 57, '曹霞', 'B18', '18栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-057-0', 57, '曹霞', 'B18', '18栋3单元0301', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 257.04, 257.04, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 2 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-058-2', 58, '彭梓萱', 'B19', '19栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-058-1', 58, '彭梓萱', 'B19', '19栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 161.10, 161.10, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 3 DAY), '支付宝', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-058-0', 58, '彭梓萱', 'B19', '19栋1单元0802', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 161.10, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-059-2', 59, '杨敏', 'B20', '20栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 194.76, 194.76, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 4 DAY), '物业前台', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-059-1', 59, '杨敏', 'B20', '20栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-059-0', 59, '杨敏', 'B20', '20栋2单元1303', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 194.76, 0.00, 0, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), NULL, '', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PF-060-2', 60, '胡超', 'B21', '21栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 2 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), INTERVAL 14 DAY)),
  ('PF-060-1', 60, '胡超', 'B21', '21栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), INTERVAL 14 DAY)),
  ('PF-060-0', 60, '胡超', 'B21', '21栋3单元1804', '物业费', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 0 MONTH), '%Y-%m'), 231.48, 231.48, 1, LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 1 DAY), '微信', '物业费 · 按建筑面积 1.8 元/㎡·月', 1, DATE_SUB(LAST_DAY(DATE_SUB(CURDATE(), INTERVAL 0 MONTH)), INTERVAL 14 DAY)),
  ('PK-001-0', 6, '周杰', 'B6', '6栋2单元1201', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·0077A', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-002-0', 11, '许静', 'B3', '3栋4单元0702', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·0154M', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-003-0', 16, '韩静', 'B12', '12栋1单元1804', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·0231Q', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-004-0', 21, '罗思远', 'B17', '17栋3单元0301', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·0308D', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-005-0', 26, '高涛', 'B22', '22栋2单元0802', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·0385F', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-006-0', 31, '吴嘉怡', 'B27', '27栋1单元1303', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·0462K', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-007-0', 36, '陈玉兰', 'B32', '32栋3单元1804', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·0539A', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-008-0', 41, '吕勇', 'B2', '2栋2单元0301', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·0616M', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-009-0', 46, '许诗涵', 'B7', '7栋1单元0802', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·0693Q', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-010-0', 51, '萧刚', 'B12', '12栋3单元1303', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·0770D', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-011-0', 56, '韩静', 'B17', '17栋2单元1804', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·0847F', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-012-0', 1, '李明', 'B2', '2栋3单元1202', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·0924K', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-013-0', 6, '周杰', 'B6', '6栋2单元1201', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·1001A', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-014-0', 11, '许静', 'B3', '3栋4单元0702', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·1078M', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-015-0', 16, '韩静', 'B12', '12栋1单元1804', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 0.00, 0, LAST_DAY(CURDATE()), NULL, '', '月租车位 赣G·1155Q', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('PK-016-0', 21, '罗思远', 'B17', '17栋3单元0301', '车位管理费', DATE_FORMAT(CURDATE(), '%Y-%m'), 80.00, 80.00, 1, LAST_DAY(CURDATE()), DATE_SUB(CURDATE(), INTERVAL 3 DAY), '微信', '月租车位 赣G·1232D', 1, DATE_SUB(CURDATE(), INTERVAL 6 DAY)),
  ('WT-004-0', 4, '赵磊', 'B3', '3栋2单元0601', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 39.20, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-008-0', 8, '郑强', 'B8', '8栋2单元1601', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 56.40, 56.40, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-012-0', 12, '何军', 'B4', '4栋2单元2101', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 34.90, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-016-0', 16, '韩静', 'B12', '12栋1单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 52.10, 52.10, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-020-0', 20, '胡超', 'B16', '16栋2单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 30.60, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-024-0', 24, '王雨欣', 'B20', '20栋3单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 47.80, 47.80, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-028-0', 28, '董伟', 'B24', '24栋1单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 26.30, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-032-0', 32, '何娟', 'B28', '28栋2单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 43.50, 43.50, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-036-0', 36, '陈玉兰', 'B32', '32栋3单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 22.00, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-040-0', 40, '袁佳琪', 'B1', '1栋1单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 39.20, 39.20, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-044-0', 44, '梁洋', 'B5', '5栋2单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 56.40, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-048-0', 48, '周桂英', 'B9', '9栋3单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 34.90, 34.90, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-052-0', 52, '沈欣怡', 'B13', '13栋1单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 52.10, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-056-0', 56, '韩静', 'B17', '17栋2单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 30.60, 30.60, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '支付宝', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('WT-060-0', 60, '胡超', 'B21', '21栋3单元1804', '水费', DATE_FORMAT(CURDATE(), '%Y-%m'), 47.80, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用水', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-005-0', 5, '孙丽', 'B5', '5栋1单元0902', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 88.00, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-010-0', 10, '冯磊', 'B2', '2栋1单元1803', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 131.00, 131.00, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '微信', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-015-0', 15, '郭俊杰', 'B11', '11栋3单元1303', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 79.40, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-020-0', 20, '胡超', 'B16', '16栋2单元1804', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 122.40, 122.40, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '微信', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-025-0', 25, '赵芳', 'B21', '21栋1单元0301', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 70.80, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-030-0', 30, '张子涵', 'B26', '26栋3单元0802', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 113.80, 113.80, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '微信', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-035-0', 35, '曾杰', 'B31', '31栋2单元1303', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 62.20, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-040-0', 40, '袁佳琪', 'B1', '1栋1单元1804', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 105.20, 105.20, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '微信', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-045-0', 45, '于鹏', 'B6', '6栋3单元0301', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 53.60, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-050-0', 50, '郑强', 'B11', '11栋2单元0802', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 96.60, 96.60, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '微信', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-055-0', 55, '郭俊杰', 'B16', '16栋1单元1303', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 45.00, 0.00, 0, DATE_ADD(CURDATE(), INTERVAL 12 DAY), NULL, '', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY)),
  ('EL-060-0', 60, '胡超', 'B21', '21栋3单元1804', '电费', DATE_FORMAT(CURDATE(), '%Y-%m'), 88.00, 88.00, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), '微信', '本月生活用电', 1, DATE_SUB(CURDATE(), INTERVAL 4 DAY));

-- ---------- 装修备案（待审核 / 施工中 / 已完工 / 已驳回，含逾期样例） ----------
INSERT INTO renovation (id, apply_no, owner_id, owner_name, building, room, phone, company, content, start_date, end_date, deposit, status, reviewer, review_note, created_at, reviewed_at, finished_at, community_id) VALUES
  (1, 'RE-2026-001', 3, '陈静', 'B4', '4栋1单元1503', '13800000008', '九江匠心装饰工程有限公司', '全屋水电改造、墙面翻新、定制柜体安装', DATE_ADD(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 40 DAY), 3000.00, 0, '', '', DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, NULL, 1),
  (2, 'RE-2026-002', 7, '吴敏', 'B7', '7栋1单元0803', '13800000018', '九江美居装饰有限公司', '厨房与卫生间局部改造、防水施工', DATE_ADD(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 35 DAY), 2000.00, 0, '', '', DATE_SUB(NOW(), INTERVAL 6 DAY), NULL, NULL, 1),
  (3, 'RE-2026-003', 14, '徐平', 'B10', '10栋2单元0802', '13910000137', '湖畔装修队', '客厅吊顶、地板更换、灯具安装', DATE_ADD(CURDATE(), INTERVAL 3 DAY), DATE_ADD(CURDATE(), INTERVAL 45 DAY), 2500.00, 0, '', '', DATE_SUB(NOW(), INTERVAL 7 DAY), NULL, NULL, 1),
  (4, 'RE-2026-004', 5, '孙丽', 'B5', '5栋1单元0902', '13800000016', '江西美家装饰有限公司', '全屋墙面打磨刷漆、部分插座移位', DATE_ADD(CURDATE(), INTERVAL -10 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), 2000.00, 1, '王芳', '资料齐全，同意施工，注意每日清运建筑垃圾', DATE_SUB(NOW(), INTERVAL 14 DAY), DATE_SUB(NOW(), INTERVAL 12 DAY), NULL, 1),
  (5, 'RE-2026-005', 9, '王芳', 'B1', '1栋3单元0502', '13800000020', '九江匠心装饰工程有限公司', '主卧衣柜定制、阳台封窗、墙面翻新', DATE_ADD(CURDATE(), INTERVAL -15 DAY), DATE_ADD(CURDATE(), INTERVAL 10 DAY), 3000.00, 1, '王芳', '已审核通过，施工期间请勿噪音扰民', DATE_SUB(NOW(), INTERVAL 19 DAY), DATE_SUB(NOW(), INTERVAL 17 DAY), NULL, 1),
  (6, 'RE-2026-006', 18, '彭梓萱', 'B14', '14栋3单元0802', '13910000685', '九江鼎盛装饰有限公司', '卫生间干湿分离改造、地砖铺贴', DATE_ADD(CURDATE(), INTERVAL -30 DAY), DATE_ADD(CURDATE(), INTERVAL -3 DAY), 2000.00, 1, '王芳', '已超期，请尽快完工并申请验收', DATE_SUB(NOW(), INTERVAL 34 DAY), DATE_SUB(NOW(), INTERVAL 32 DAY), NULL, 1),
  (7, 'RE-2026-007', 21, '罗思远', 'B17', '17栋3单元0301', '13910001096', '个人施工队（张师傅）', '阳台墙面贴砖、晾衣架安装', DATE_ADD(CURDATE(), INTERVAL -8 DAY), DATE_ADD(CURDATE(), INTERVAL 22 DAY), 1500.00, 1, '王芳', '同意施工，务必做好防水', DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY), NULL, 1),
  (8, 'RE-2026-008', 26, '高涛', 'B22', '22栋2单元0802', '13910001781', '江西美家装饰有限公司', '全屋水电改造、厨房橱柜安装', DATE_ADD(CURDATE(), INTERVAL -60 DAY), DATE_ADD(CURDATE(), INTERVAL -20 DAY), 2000.00, 2, '王芳', '已完工验收，现场清理到位，押金退还', DATE_SUB(NOW(), INTERVAL 64 DAY), DATE_SUB(NOW(), INTERVAL 62 DAY), DATE_SUB(NOW(), INTERVAL 18 DAY), 1),
  (9, 'RE-2026-009', 33, '谢飞', 'B29', '29栋3单元0301', '13910002740', '九江匠心装饰工程有限公司', '客厅背景墙、卧室地板更换', DATE_ADD(CURDATE(), INTERVAL -50 DAY), DATE_ADD(CURDATE(), INTERVAL -15 DAY), 2500.00, 2, '王芳', '验收合格，押金已退', DATE_SUB(NOW(), INTERVAL 54 DAY), DATE_SUB(NOW(), INTERVAL 52 DAY), DATE_SUB(NOW(), INTERVAL 13 DAY), 1),
  (10, 'RE-2026-010', 40, '袁佳琪', 'B1', '1栋1单元1804', '13910003699', '未备案装修队', '拆除承重墙、改变房屋主体结构', DATE_ADD(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 0.00, 3, '王芳', '装修内容涉及承重结构改动且未提供设计图纸与施工资质，暂不予通过', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), NULL, 1),
  (11, 'RE-2026-011', 48, '周桂英', 'B9', '9栋3单元1804', '13910004795', '个人施工队（李师傅）', '卫生间扩大、墙体拆除', DATE_ADD(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), 1000.00, 3, '王芳', '涉及墙体拆改，需补充设计方案及资质材料后重新申请', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), NULL, 1),
  (12, 'RE-2026-012', 52, '沈欣怡', 'B13', '13栋1单元1804', '13910005343', '九江美居装饰有限公司', '全屋墙面刷新、门套更换', DATE_ADD(CURDATE(), INTERVAL -20 DAY), DATE_ADD(CURDATE(), INTERVAL 15 DAY), 2000.00, 1, '王芳', '同意施工，押金已收', DATE_SUB(NOW(), INTERVAL 24 DAY), DATE_SUB(NOW(), INTERVAL 22 DAY), NULL, 1);

-- ---------- 业主议事投票（4 个议题：进行中 2 / 已结束 1 / 未开始 1） ----------
INSERT INTO vote (id, title, description, start_date, end_date, status, created_by, created_at, community_id) VALUES
  (1, '小区电动自行车充电桩选址意见征集', '为解决楼道飞线充电隐患，现就小区电动自行车集中充电桩选址方案征集全体业主意见，请选择您支持的方案。', DATE_ADD(CURDATE(), INTERVAL -6 DAY), DATE_ADD(CURDATE(), INTERVAL 5 DAY), 1, '业委会（物业代录）', DATE_SUB(NOW(), INTERVAL 7 DAY), 1),
  (2, '2026 年下半年物业服务满意度调查', '请您对小区保洁、绿化、安保、维修响应及客服服务进行总体评价，调查结果将作为服务质量改进与年度考核的重要依据。', DATE_ADD(CURDATE(), INTERVAL -10 DAY), DATE_ADD(CURDATE(), INTERVAL 3 DAY), 1, '业委会（物业代录）', DATE_SUB(NOW(), INTERVAL 11 DAY), 1),
  (3, '东门开放时间调整方案表决', '结合业主夜间出行需求与小区安全管理，现对小区东门开放时间调整方案进行表决，请全体业主积极参与。', DATE_ADD(CURDATE(), INTERVAL -20 DAY), DATE_ADD(CURDATE(), INTERVAL -2 DAY), 2, '业委会（物业代录）', DATE_SUB(NOW(), INTERVAL 21 DAY), 1),
  (4, '小区公共收益使用方向意见征集', '拟将电梯广告、快递柜场地等公共收益用于补充住宅专项维修资金或增设儿童游乐设施，现征求广大业主意见。', DATE_ADD(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 9 DAY), 0, '业委会（物业代录）', DATE_SUB(NOW(), INTERVAL 3 DAY), 1);

INSERT INTO vote_option (id, vote_id, label, sort_no) VALUES
  (1, 1, 'A区西侧空地（近1号楼）', 1),
  (2, 1, 'B区地下车库入口旁', 2),
  (3, 1, 'C区北门内侧', 3),
  (4, 1, '1号楼前广场', 4),
  (5, 2, '非常满意', 1),
  (6, 2, '满意', 2),
  (7, 2, '一般', 3),
  (8, 2, '不满意', 4),
  (9, 3, '06:00—22:00', 1),
  (10, 3, '05:30—23:00', 2),
  (11, 3, '维持 06:30—22:00', 3),
  (12, 4, '补充住宅专项维修资金', 1),
  (13, 4, '增设儿童游乐设施', 2),
  (14, 4, '改造地下车库照明', 3),
  (15, 4, '其他（请在备注说明）', 4);

INSERT INTO vote_ballot (vote_id, option_id, owner_id, owner_name, building, room, created_at, community_id) VALUES
  (1, 2, 2, '刘洋', 'B1', '1栋2单元0805', DATE_SUB(NOW(), INTERVAL 1 HOUR), 1),
  (1, 1, 3, '陈静', 'B4', '4栋1单元1503', DATE_SUB(NOW(), INTERVAL 2 HOUR), 1),
  (1, 4, 4, '赵磊', 'B3', '3栋2单元0601', DATE_SUB(NOW(), INTERVAL 3 HOUR), 1),
  (1, 3, 5, '孙丽', 'B5', '5栋1单元0902', DATE_SUB(NOW(), INTERVAL 4 HOUR), 1),
  (1, 2, 6, '周杰', 'B6', '6栋2单元1201', DATE_SUB(NOW(), INTERVAL 5 HOUR), 1),
  (1, 1, 7, '吴敏', 'B7', '7栋1单元0803', DATE_SUB(NOW(), INTERVAL 6 HOUR), 1),
  (1, 4, 8, '郑强', 'B8', '8栋2单元1601', DATE_SUB(NOW(), INTERVAL 7 HOUR), 1),
  (1, 3, 9, '王芳', 'B1', '1栋3单元0502', DATE_SUB(NOW(), INTERVAL 8 HOUR), 1),
  (1, 2, 10, '冯磊', 'B2', '2栋1单元1803', DATE_SUB(NOW(), INTERVAL 9 HOUR), 1),
  (1, 1, 11, '许静', 'B3', '3栋4单元0702', DATE_SUB(NOW(), INTERVAL 10 HOUR), 1),
  (1, 4, 12, '何军', 'B4', '4栋2单元2101', DATE_SUB(NOW(), INTERVAL 11 HOUR), 1),
  (1, 3, 13, '刘秀英', 'B9', '9栋1单元0301', DATE_SUB(NOW(), INTERVAL 12 HOUR), 1),
  (1, 2, 14, '徐平', 'B10', '10栋2单元0802', DATE_SUB(NOW(), INTERVAL 13 HOUR), 1),
  (1, 1, 15, '郭俊杰', 'B11', '11栋3单元1303', DATE_SUB(NOW(), INTERVAL 14 HOUR), 1),
  (1, 4, 16, '韩静', 'B12', '12栋1单元1804', DATE_SUB(NOW(), INTERVAL 15 HOUR), 1),
  (1, 3, 17, '曹霞', 'B13', '13栋2单元0301', DATE_SUB(NOW(), INTERVAL 16 HOUR), 1),
  (1, 2, 18, '彭梓萱', 'B14', '14栋3单元0802', DATE_SUB(NOW(), INTERVAL 17 HOUR), 1),
  (1, 1, 19, '杨敏', 'B15', '15栋1单元1303', DATE_SUB(NOW(), INTERVAL 18 HOUR), 1),
  (1, 4, 20, '胡超', 'B16', '16栋2单元1804', DATE_SUB(NOW(), INTERVAL 19 HOUR), 1),
  (1, 3, 21, '罗思远', 'B17', '17栋3单元0301', DATE_SUB(NOW(), INTERVAL 20 HOUR), 1),
  (1, 2, 22, '冯娜', 'B18', '18栋1单元0802', DATE_SUB(NOW(), INTERVAL 21 HOUR), 1),
  (1, 1, 23, '邓明', 'B19', '19栋2单元1303', DATE_SUB(NOW(), INTERVAL 22 HOUR), 1),
  (1, 4, 24, '王雨欣', 'B20', '20栋3单元1804', DATE_SUB(NOW(), INTERVAL 23 HOUR), 1),
  (1, 3, 25, '赵芳', 'B21', '21栋1单元0301', DATE_SUB(NOW(), INTERVAL 24 HOUR), 1),
  (1, 2, 26, '高涛', 'B22', '22栋2单元0802', DATE_SUB(NOW(), INTERVAL 25 HOUR), 1),
  (1, 1, 27, '宋浩然', 'B23', '23栋3单元1303', DATE_SUB(NOW(), INTERVAL 26 HOUR), 1),
  (1, 4, 28, '董伟', 'B24', '24栋1单元1804', DATE_SUB(NOW(), INTERVAL 27 HOUR), 1),
  (1, 3, 29, '傅艳', 'B25', '25栋2单元0301', DATE_SUB(NOW(), INTERVAL 28 HOUR), 1),
  (1, 2, 30, '张子涵', 'B26', '26栋3单元0802', DATE_SUB(NOW(), INTERVAL 29 HOUR), 1),
  (1, 1, 31, '吴嘉怡', 'B27', '27栋1单元1303', DATE_SUB(NOW(), INTERVAL 30 HOUR), 1),
  (2, 5, 27, '宋浩然', 'B23', '23栋3单元1303', DATE_SUB(NOW(), INTERVAL 1 HOUR), 1),
  (2, 5, 28, '董伟', 'B24', '24栋1单元1804', DATE_SUB(NOW(), INTERVAL 2 HOUR), 1),
  (2, 5, 29, '傅艳', 'B25', '25栋2单元0301', DATE_SUB(NOW(), INTERVAL 3 HOUR), 1),
  (2, 5, 30, '张子涵', 'B26', '26栋3单元0802', DATE_SUB(NOW(), INTERVAL 4 HOUR), 1),
  (2, 6, 31, '吴嘉怡', 'B27', '27栋1单元1303', DATE_SUB(NOW(), INTERVAL 5 HOUR), 1),
  (2, 6, 32, '何娟', 'B28', '28栋2单元1804', DATE_SUB(NOW(), INTERVAL 6 HOUR), 1),
  (2, 6, 33, '谢飞', 'B29', '29栋3单元0301', DATE_SUB(NOW(), INTERVAL 7 HOUR), 1),
  (2, 6, 34, '程晨曦', 'B30', '30栋1单元0802', DATE_SUB(NOW(), INTERVAL 8 HOUR), 1),
  (2, 7, 35, '曾杰', 'B31', '31栋2单元1303', DATE_SUB(NOW(), INTERVAL 9 HOUR), 1),
  (2, 8, 36, '陈玉兰', 'B32', '32栋3单元1804', DATE_SUB(NOW(), INTERVAL 10 HOUR), 1),
  (2, 5, 37, '孙子墨', 'B33', '33栋1单元0301', DATE_SUB(NOW(), INTERVAL 11 HOUR), 1),
  (2, 5, 38, '马军', 'B34', '34栋2单元0802', DATE_SUB(NOW(), INTERVAL 12 HOUR), 1),
  (2, 5, 39, '唐红', 'B35', '35栋3单元1303', DATE_SUB(NOW(), INTERVAL 13 HOUR), 1),
  (2, 5, 40, '袁佳琪', 'B1', '1栋1单元1804', DATE_SUB(NOW(), INTERVAL 14 HOUR), 1),
  (2, 6, 41, '吕勇', 'B2', '2栋2单元0301', DATE_SUB(NOW(), INTERVAL 15 HOUR), 1),
  (2, 6, 42, '黄华', 'B3', '3栋3单元0802', DATE_SUB(NOW(), INTERVAL 16 HOUR), 1),
  (2, 6, 43, '朱宇轩', 'B4', '4栋1单元1303', DATE_SUB(NOW(), INTERVAL 17 HOUR), 1),
  (2, 6, 44, '梁洋', 'B5', '5栋2单元1804', DATE_SUB(NOW(), INTERVAL 18 HOUR), 1),
  (2, 7, 45, '于鹏', 'B6', '6栋3单元0301', DATE_SUB(NOW(), INTERVAL 19 HOUR), 1),
  (2, 8, 46, '许诗涵', 'B7', '7栋1单元0802', DATE_SUB(NOW(), INTERVAL 20 HOUR), 1),
  (2, 5, 47, '李磊', 'B8', '8栋2单元1303', DATE_SUB(NOW(), INTERVAL 21 HOUR), 1),
  (2, 5, 48, '周桂英', 'B9', '9栋3单元1804', DATE_SUB(NOW(), INTERVAL 22 HOUR), 1),
  (2, 5, 49, '林一鸣', 'B10', '10栋1单元0301', DATE_SUB(NOW(), INTERVAL 23 HOUR), 1),
  (2, 5, 50, '郑强', 'B11', '11栋2单元0802', DATE_SUB(NOW(), INTERVAL 24 HOUR), 1),
  (2, 6, 51, '萧刚', 'B12', '12栋3单元1303', DATE_SUB(NOW(), INTERVAL 25 HOUR), 1),
  (2, 6, 52, '沈欣怡', 'B13', '13栋1单元1804', DATE_SUB(NOW(), INTERVAL 26 HOUR), 1),
  (2, 6, 53, '刘秀英', 'B14', '14栋2单元0301', DATE_SUB(NOW(), INTERVAL 27 HOUR), 1),
  (2, 6, 54, '徐平', 'B15', '15栋3单元0802', DATE_SUB(NOW(), INTERVAL 28 HOUR), 1),
  (2, 7, 55, '郭俊杰', 'B16', '16栋1单元1303', DATE_SUB(NOW(), INTERVAL 29 HOUR), 1),
  (3, 11, 1, '李明', 'B2', '2栋3单元1202', DATE_SUB(NOW(), INTERVAL 1 HOUR), 1),
  (3, 10, 2, '刘洋', 'B1', '1栋2单元0805', DATE_SUB(NOW(), INTERVAL 2 HOUR), 1),
  (3, 9, 3, '陈静', 'B4', '4栋1单元1503', DATE_SUB(NOW(), INTERVAL 3 HOUR), 1),
  (3, 11, 4, '赵磊', 'B3', '3栋2单元0601', DATE_SUB(NOW(), INTERVAL 4 HOUR), 1),
  (3, 10, 5, '孙丽', 'B5', '5栋1单元0902', DATE_SUB(NOW(), INTERVAL 5 HOUR), 1),
  (3, 9, 6, '周杰', 'B6', '6栋2单元1201', DATE_SUB(NOW(), INTERVAL 6 HOUR), 1),
  (3, 11, 7, '吴敏', 'B7', '7栋1单元0803', DATE_SUB(NOW(), INTERVAL 7 HOUR), 1),
  (3, 10, 8, '郑强', 'B8', '8栋2单元1601', DATE_SUB(NOW(), INTERVAL 8 HOUR), 1),
  (3, 9, 9, '王芳', 'B1', '1栋3单元0502', DATE_SUB(NOW(), INTERVAL 9 HOUR), 1),
  (3, 11, 10, '冯磊', 'B2', '2栋1单元1803', DATE_SUB(NOW(), INTERVAL 10 HOUR), 1),
  (3, 10, 11, '许静', 'B3', '3栋4单元0702', DATE_SUB(NOW(), INTERVAL 11 HOUR), 1),
  (3, 9, 12, '何军', 'B4', '4栋2单元2101', DATE_SUB(NOW(), INTERVAL 12 HOUR), 1),
  (3, 11, 13, '刘秀英', 'B9', '9栋1单元0301', DATE_SUB(NOW(), INTERVAL 13 HOUR), 1),
  (3, 10, 14, '徐平', 'B10', '10栋2单元0802', DATE_SUB(NOW(), INTERVAL 14 HOUR), 1),
  (3, 9, 15, '郭俊杰', 'B11', '11栋3单元1303', DATE_SUB(NOW(), INTERVAL 15 HOUR), 1),
  (3, 11, 16, '韩静', 'B12', '12栋1单元1804', DATE_SUB(NOW(), INTERVAL 16 HOUR), 1),
  (3, 10, 17, '曹霞', 'B13', '13栋2单元0301', DATE_SUB(NOW(), INTERVAL 17 HOUR), 1),
  (3, 9, 18, '彭梓萱', 'B14', '14栋3单元0802', DATE_SUB(NOW(), INTERVAL 18 HOUR), 1),
  (3, 11, 19, '杨敏', 'B15', '15栋1单元1303', DATE_SUB(NOW(), INTERVAL 19 HOUR), 1),
  (3, 10, 20, '胡超', 'B16', '16栋2单元1804', DATE_SUB(NOW(), INTERVAL 20 HOUR), 1),
  (3, 9, 21, '罗思远', 'B17', '17栋3单元0301', DATE_SUB(NOW(), INTERVAL 21 HOUR), 1),
  (3, 11, 22, '冯娜', 'B18', '18栋1单元0802', DATE_SUB(NOW(), INTERVAL 22 HOUR), 1),
  (3, 10, 23, '邓明', 'B19', '19栋2单元1303', DATE_SUB(NOW(), INTERVAL 23 HOUR), 1),
  (3, 9, 24, '王雨欣', 'B20', '20栋3单元1804', DATE_SUB(NOW(), INTERVAL 24 HOUR), 1),
  (3, 11, 25, '赵芳', 'B21', '21栋1单元0301', DATE_SUB(NOW(), INTERVAL 25 HOUR), 1),
  (3, 10, 26, '高涛', 'B22', '22栋2单元0802', DATE_SUB(NOW(), INTERVAL 26 HOUR), 1),
  (3, 9, 27, '宋浩然', 'B23', '23栋3单元1303', DATE_SUB(NOW(), INTERVAL 27 HOUR), 1),
  (3, 11, 28, '董伟', 'B24', '24栋1单元1804', DATE_SUB(NOW(), INTERVAL 28 HOUR), 1),
  (3, 10, 29, '傅艳', 'B25', '25栋2单元0301', DATE_SUB(NOW(), INTERVAL 29 HOUR), 1),
  (3, 9, 30, '张子涵', 'B26', '26栋3单元0802', DATE_SUB(NOW(), INTERVAL 30 HOUR), 1),
  (3, 11, 31, '吴嘉怡', 'B27', '27栋1单元1303', DATE_SUB(NOW(), INTERVAL 1 HOUR), 1),
  (3, 10, 32, '何娟', 'B28', '28栋2单元1804', DATE_SUB(NOW(), INTERVAL 2 HOUR), 1),
  (3, 9, 33, '谢飞', 'B29', '29栋3单元0301', DATE_SUB(NOW(), INTERVAL 3 HOUR), 1),
  (3, 11, 34, '程晨曦', 'B30', '30栋1单元0802', DATE_SUB(NOW(), INTERVAL 4 HOUR), 1),
  (3, 10, 35, '曾杰', 'B31', '31栋2单元1303', DATE_SUB(NOW(), INTERVAL 5 HOUR), 1),
  (3, 9, 36, '陈玉兰', 'B32', '32栋3单元1804', DATE_SUB(NOW(), INTERVAL 6 HOUR), 1),
  (3, 11, 37, '孙子墨', 'B33', '33栋1单元0301', DATE_SUB(NOW(), INTERVAL 7 HOUR), 1),
  (3, 10, 38, '马军', 'B34', '34栋2单元0802', DATE_SUB(NOW(), INTERVAL 8 HOUR), 1),
  (3, 9, 39, '唐红', 'B35', '35栋3单元1303', DATE_SUB(NOW(), INTERVAL 9 HOUR), 1),
  (3, 11, 40, '袁佳琪', 'B1', '1栋1单元1804', DATE_SUB(NOW(), INTERVAL 10 HOUR), 1),
  (3, 10, 41, '吕勇', 'B2', '2栋2单元0301', DATE_SUB(NOW(), INTERVAL 11 HOUR), 1),
  (3, 9, 42, '黄华', 'B3', '3栋3单元0802', DATE_SUB(NOW(), INTERVAL 12 HOUR), 1),
  (3, 11, 43, '朱宇轩', 'B4', '4栋1单元1303', DATE_SUB(NOW(), INTERVAL 13 HOUR), 1),
  (3, 10, 44, '梁洋', 'B5', '5栋2单元1804', DATE_SUB(NOW(), INTERVAL 14 HOUR), 1),
  (3, 9, 45, '于鹏', 'B6', '6栋3单元0301', DATE_SUB(NOW(), INTERVAL 15 HOUR), 1);

-- v9 自增校正
ALTER TABLE building AUTO_INCREMENT = 5000;
ALTER TABLE fee_standard AUTO_INCREMENT = 5000;
ALTER TABLE fee_bill AUTO_INCREMENT = 5000;
ALTER TABLE renovation AUTO_INCREMENT = 5000;
ALTER TABLE vote AUTO_INCREMENT = 5000;
ALTER TABLE vote_option AUTO_INCREMENT = 5000;
ALTER TABLE vote_ballot AUTO_INCREMENT = 5000;

-- ===== v9 DATA END =====
