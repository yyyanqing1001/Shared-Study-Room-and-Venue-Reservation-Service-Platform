-- 演示用基础数据（不是建表脚本，表结构仍由小组统一维护）
-- 用途：让「场地列表 / 日历 / 预约 / 计价」这些接口有数据可返回。
-- 执行：mysql -u root -p stdyroom < docs/db/seed_demo_data.sql
-- 可重复执行：先按名称清理再插入。

DELETE FROM venue_price_rules WHERE venue_id IN (SELECT id FROM venues WHERE name IN ('静园自习室 A101', '研讨室 B203', '阶梯自习区 C301'));
DELETE FROM venue_opening_rules WHERE venue_id IN (SELECT id FROM venues WHERE name IN ('静园自习室 A101', '研讨室 B203', '阶梯自习区 C301'));
DELETE FROM venues WHERE name IN ('静园自习室 A101', '研讨室 B203', '阶梯自习区 C301');

INSERT INTO venues (name, type, address, capacity, facilities, status) VALUES
('静园自习室 A101', 'STUDY_ROOM', '图书馆 1 层东侧', 40, '静音空调、独立插座、护眼灯', 'AVAILABLE'),
('研讨室 B203', 'SEMINAR_ROOM', '教学楼 B 座 2 层', 10, '投影、白板、视频会议', 'AVAILABLE'),
('阶梯自习区 C301', 'OPEN_AREA', '第三教学楼 3 层', 120, '自然采光、公共电源', 'AVAILABLE');

-- 每天 08:00-22:00（研讨室 09:00-21:00）
INSERT INTO venue_opening_rules (venue_id, day_of_week, start_time, end_time)
SELECT v.id, d.n, '08:00:00', '22:00:00'
FROM venues v JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7) d
WHERE v.name IN ('静园自习室 A101', '阶梯自习区 C301');

INSERT INTO venue_opening_rules (venue_id, day_of_week, start_time, end_time)
SELECT v.id, d.n, '09:00:00', '21:00:00'
FROM venues v JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7) d
WHERE v.name = '研讨室 B203';

-- 计价：自习室 8-12 点 8 元/时、12-18 点 10 元/时、18-22 点 6 元/时；研讨室 20 元/时；阶梯区 4 元/时
INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price)
SELECT id, '08:00:00', '12:00:00', 'ALL', 8.00 FROM venues WHERE name = '静园自习室 A101';
INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price)
SELECT id, '12:00:00', '18:00:00', 'ALL', 10.00 FROM venues WHERE name = '静园自习室 A101';
INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price)
SELECT id, '18:00:00', '22:00:00', 'ALL', 6.00 FROM venues WHERE name = '静园自习室 A101';
INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price)
SELECT id, '09:00:00', '21:00:00', 'ALL', 20.00 FROM venues WHERE name = '研讨室 B203';
INSERT INTO venue_price_rules (venue_id, start_time, end_time, user_type, price)
SELECT id, '08:00:00', '22:00:00', 'ALL', 4.00 FROM venues WHERE name = '阶梯自习区 C301';
