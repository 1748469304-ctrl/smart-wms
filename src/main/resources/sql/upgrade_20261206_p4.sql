-- ============================================================
-- AI星辰WMS 第三方对接与工程化（P4/P5）
-- 执行：mysql -uwms_user -pwms123456 smart_wms < upgrade_20261206_p4.sql
-- 可重复执行
-- ============================================================

-- 开放接口（ERP/OMS）幂等记录：同一 request_id 重复推送只处理一次
CREATE TABLE IF NOT EXISTS sys_open_request (
  request_id VARCHAR(64) NOT NULL COMMENT '请求方生成的唯一请求号（X-Request-Id）',
  biz_type VARCHAR(32) NOT NULL COMMENT 'asn / outbound',
  biz_no VARCHAR(64) DEFAULT NULL COMMENT '生成的单据号',
  result_json TEXT COMMENT '首次处理结果，重复请求原样返回',
  create_time DATETIME NOT NULL,
  PRIMARY KEY (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放接口幂等请求记录';

-- 站内通知：物联网告警、系统消息。写入经 RabbitMQ 异步，Broker 不可用时同步落库
CREATE TABLE IF NOT EXISTS sys_notification (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  type VARCHAR(32) NOT NULL COMMENT 'alarm / system',
  level TINYINT NOT NULL DEFAULT 2 COMMENT '1 提示 2 警告 3 严重',
  title VARCHAR(100) NOT NULL,
  content VARCHAR(500) NOT NULL,
  is_read TINYINT NOT NULL DEFAULT 0 COMMENT '0 未读 1 已读',
  biz_key VARCHAR(64) DEFAULT NULL COMMENT '关联业务标识，如告警记录ID',
  create_time DATETIME DEFAULT NULL,
  update_time DATETIME DEFAULT NULL,
  create_by VARCHAR(64) DEFAULT NULL,
  update_by VARCHAR(64) DEFAULT NULL,
  del_flag TINYINT NOT NULL DEFAULT 0,
  KEY idx_read (is_read, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知消息';
