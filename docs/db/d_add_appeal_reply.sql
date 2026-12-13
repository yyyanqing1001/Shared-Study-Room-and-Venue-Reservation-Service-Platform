-- ============================================================================
-- D 模块补充列（非破坏性：只 ADD COLUMN，不改任何既有列，不影响组员代码）
--
-- 背景：小组统一建的表里，违规表没有申诉状态位、评价表没有匿名/回复位，
--       而需求要求「违规可申诉、评价可回复」。这里补列，既有字段一个不动。
--
-- 执行：mysql -u root -p stdyroom < docs/db/d_add_appeal_reply.sql
-- 回滚：见文件末尾（两条 ALTER TABLE ... DROP COLUMN）
-- ============================================================================

-- 违规记录：申诉闭环 + 生效状态 + 发生时间
ALTER TABLE violation_records
  ADD COLUMN penalty varchar(50) NULL COMMENT '处罚说明' AFTER description,
  ADD COLUMN status varchar(20) NOT NULL DEFAULT 'EFFECTIVE' COMMENT 'EFFECTIVE 生效 / REVOKED 撤销' AFTER penalty,
  ADD COLUMN appeal_status varchar(20) NOT NULL DEFAULT 'NONE' COMMENT 'NONE / PENDING / APPROVED / REJECTED' AFTER status,
  ADD COLUMN appeal_reason varchar(255) NULL COMMENT '学生申诉理由' AFTER appeal_status,
  ADD COLUMN appeal_time datetime NULL COMMENT '提交申诉时间' AFTER appeal_reason,
  ADD COLUMN appeal_handler_id bigint NULL COMMENT '处理人 users.id' AFTER appeal_time,
  ADD COLUMN appeal_handle_remark varchar(255) NULL COMMENT '处理意见' AFTER appeal_handler_id,
  ADD COLUMN appeal_handle_time datetime NULL COMMENT '处理时间' AFTER appeal_handle_remark,
  ADD COLUMN occur_time datetime NULL COMMENT '违规发生时间（用于时间线展示）' AFTER appeal_handle_time,
  ADD COLUMN updated_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间' AFTER occur_time;

-- 评价表：图片、匿名、运营回复
ALTER TABLE venue_reviews
  ADD COLUMN images varchar(500) NULL COMMENT '逗号分隔图片地址' AFTER content,
  ADD COLUMN anonymous tinyint(1) NOT NULL DEFAULT 0 COMMENT '1=匿名展示' AFTER images,
  ADD COLUMN reply varchar(500) NULL COMMENT '运营回复内容' AFTER anonymous,
  ADD COLUMN reply_time datetime NULL COMMENT '回复时间' AFTER reply;

-- ---------------------------------------------------------------------------
-- 回滚（需要时手动执行）
-- ALTER TABLE violation_records
--   DROP COLUMN penalty, DROP COLUMN status, DROP COLUMN appeal_status,
--   DROP COLUMN appeal_reason, DROP COLUMN appeal_time, DROP COLUMN appeal_handler_id,
--   DROP COLUMN appeal_handle_remark, DROP COLUMN appeal_handle_time,
--   DROP COLUMN occur_time, DROP COLUMN updated_at;
-- ALTER TABLE venue_reviews
--   DROP COLUMN images, DROP COLUMN anonymous, DROP COLUMN reply, DROP COLUMN reply_time;
-- ---------------------------------------------------------------------------
