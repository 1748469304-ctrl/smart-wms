-- ============================================================
-- AI星辰WMS 物联网监控（P3）：物模型、设备、告警规则、告警记录、遥测数据
-- 执行：mysql -uwms_user -pwms123456 smart_wms < upgrade_20261206_iot.sql
-- 可重复执行
-- 说明：遥测数据默认存 MySQL（iot_telemetry，按天清理）；
--       部署了 InfluxDB 时可把 IotTelemetryMapper 的实现替换为时序库，接口不变。
-- ============================================================

CREATE TABLE IF NOT EXISTS iot_product (
  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '产品ID',
  product_key VARCHAR(64) NOT NULL COMMENT '产品标识，对应 MQTT 主题 wms/{productKey}/... 的一级',
  product_name VARCHAR(100) NOT NULL COMMENT '产品名称',
  category VARCHAR(50) DEFAULT NULL COMMENT '产品品类',
  thing_model_json TEXT COMMENT '物模型 JSON：properties 属性 / events 事件 / services 服务',
  description VARCHAR(255) DEFAULT NULL COMMENT '产品描述',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  create_time DATETIME DEFAULT NULL,
  update_time DATETIME DEFAULT NULL,
  create_by VARCHAR(64) DEFAULT NULL,
  update_by VARCHAR(64) DEFAULT NULL,
  del_flag TINYINT NOT NULL DEFAULT 0,
  KEY idx_product_key (product_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物联网产品（物模型）';

CREATE TABLE IF NOT EXISTS iot_device (
  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '设备ID',
  product_id BIGINT NOT NULL COMMENT '所属产品',
  product_key VARCHAR(64) NOT NULL COMMENT '冗余产品标识，用于上报时定位',
  device_no VARCHAR(64) NOT NULL COMMENT '设备编号，产品内唯一',
  device_name VARCHAR(100) NOT NULL COMMENT '设备名称',
  location_id BIGINT DEFAULT NULL COMMENT '安装库位，可空',
  secret VARCHAR(64) NOT NULL COMMENT '设备密钥：HTTP 上报用 X-Device-Secret，MQTT 由 Broker 校验',
  report_interval_sec INT NOT NULL DEFAULT 30 COMMENT '上报周期（秒），超过 3 个周期无数据判定离线',
  online TINYINT NOT NULL DEFAULT 0 COMMENT '1 在线 0 离线',
  last_data_json VARCHAR(1000) DEFAULT NULL COMMENT '最近一次上报的属性值',
  last_time DATETIME DEFAULT NULL COMMENT '最近一次上报时间',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  remark VARCHAR(255) DEFAULT NULL,
  create_time DATETIME DEFAULT NULL,
  update_time DATETIME DEFAULT NULL,
  create_by VARCHAR(64) DEFAULT NULL,
  update_by VARCHAR(64) DEFAULT NULL,
  del_flag TINYINT NOT NULL DEFAULT 0,
  KEY idx_pk_no (product_key, device_no),
  KEY idx_online (online)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物联网设备';

CREATE TABLE IF NOT EXISTS iot_alarm_rule (
  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '规则ID',
  rule_name VARCHAR(100) NOT NULL COMMENT '规则名称',
  product_id BIGINT NOT NULL COMMENT '适用产品',
  device_id BIGINT DEFAULT NULL COMMENT '适用设备；为空表示该产品下全部设备',
  identifier VARCHAR(64) NOT NULL COMMENT '属性或事件标识',
  operator VARCHAR(10) NOT NULL COMMENT 'GT/LT/GTE/LTE/EQ/EVENT',
  threshold DECIMAL(14,3) DEFAULT NULL COMMENT '阈值，EVENT 时为空',
  level TINYINT NOT NULL DEFAULT 2 COMMENT '1 提示 2 警告 3 严重',
  message VARCHAR(255) DEFAULT NULL COMMENT '告警内容，为空则自动生成',
  silence_sec INT NOT NULL DEFAULT 300 COMMENT '同一设备同一规则的静默期（秒），避免告警风暴',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  create_time DATETIME DEFAULT NULL,
  update_time DATETIME DEFAULT NULL,
  create_by VARCHAR(64) DEFAULT NULL,
  update_by VARCHAR(64) DEFAULT NULL,
  del_flag TINYINT NOT NULL DEFAULT 0,
  KEY idx_product (product_id, device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物联网告警规则';

CREATE TABLE IF NOT EXISTS iot_alarm_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '告警记录ID',
  rule_id BIGINT NOT NULL COMMENT '命中的规则',
  device_id BIGINT NOT NULL COMMENT '设备ID',
  product_key VARCHAR(64) NOT NULL,
  device_no VARCHAR(64) NOT NULL,
  identifier VARCHAR(64) NOT NULL COMMENT '触发的属性或事件',
  operator VARCHAR(10) NOT NULL,
  threshold DECIMAL(14,3) DEFAULT NULL COMMENT '阈值',
  actual_value DECIMAL(14,3) DEFAULT NULL COMMENT '实际值，事件类告警为空',
  level TINYINT NOT NULL COMMENT '1 提示 2 警告 3 严重',
  message VARCHAR(255) NOT NULL COMMENT '告警内容',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0 未处理 1 已处理',
  alarm_time DATETIME NOT NULL COMMENT '告警时间',
  handle_by VARCHAR(64) DEFAULT NULL,
  handle_time DATETIME DEFAULT NULL,
  handle_remark VARCHAR(255) DEFAULT NULL,
  create_time DATETIME DEFAULT NULL,
  update_time DATETIME DEFAULT NULL,
  create_by VARCHAR(64) DEFAULT NULL,
  update_by VARCHAR(64) DEFAULT NULL,
  del_flag TINYINT NOT NULL DEFAULT 0,
  KEY idx_status_time (status, alarm_time),
  KEY idx_rule_device (rule_id, device_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物联网告警记录';

CREATE TABLE IF NOT EXISTS iot_telemetry (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  device_id BIGINT NOT NULL,
  identifier VARCHAR(64) NOT NULL COMMENT '属性标识',
  value_num DECIMAL(14,3) DEFAULT NULL COMMENT '数值型属性值',
  value_str VARCHAR(200) DEFAULT NULL COMMENT '非数值型属性值',
  create_time DATETIME NOT NULL COMMENT '上报时间',
  KEY idx_device_time (device_id, identifier, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备遥测数据（时序）';

-- ---------- 种子数据（幂等）：环境传感器产品 + 两台设备 + 两条规则 ----------
INSERT INTO iot_product (product_key, product_name, category, thing_model_json, description, status, create_time)
SELECT 'env-sensor', '环境传感器', '传感类',
       '{"properties":[{"identifier":"temperature","name":"温度","unit":"℃","dataType":"float"},{"identifier":"humidity","name":"湿度","unit":"%","dataType":"float"}],"events":[{"identifier":"overheat","name":"超温"}],"services":[{"identifier":"reboot","name":"远程重启"}]}',
       '采集仓库温度与湿度，超温或离线时产生告警', 1, NOW()
WHERE NOT EXISTS (SELECT 1 FROM iot_product WHERE product_key = 'env-sensor' AND del_flag = 0);

INSERT INTO iot_device (product_id, product_key, device_no, device_name, location_id, secret, report_interval_sec, status, remark, create_time)
SELECT p.id, p.product_key, 'ENV-001', 'A区温湿度传感器', 1, 'env001secret', 30, 1, '演示设备：可用 scripts/iot_simulator.py 模拟上报', NOW()
FROM iot_product p WHERE p.product_key = 'env-sensor' AND p.del_flag = 0
  AND NOT EXISTS (SELECT 1 FROM iot_device WHERE product_key = 'env-sensor' AND device_no = 'ENV-001' AND del_flag = 0);

INSERT INTO iot_device (product_id, product_key, device_no, device_name, location_id, secret, report_interval_sec, status, remark, create_time)
SELECT p.id, p.product_key, 'ENV-002', 'B区温湿度传感器', 3, 'env002secret', 30, 1, '演示设备', NOW()
FROM iot_product p WHERE p.product_key = 'env-sensor' AND p.del_flag = 0
  AND NOT EXISTS (SELECT 1 FROM iot_device WHERE product_key = 'env-sensor' AND device_no = 'ENV-002' AND del_flag = 0);

INSERT INTO iot_alarm_rule (rule_name, product_id, device_id, identifier, operator, threshold, level, message, silence_sec, status, create_time)
SELECT '仓库温度过高', p.id, NULL, 'temperature', 'GT', 30, 2, '温度超过 30℃，请检查通风或制冷设备', 300, 1, NOW()
FROM iot_product p WHERE p.product_key = 'env-sensor' AND p.del_flag = 0
  AND NOT EXISTS (SELECT 1 FROM iot_alarm_rule r WHERE r.rule_name = '仓库温度过高' AND r.del_flag = 0);

INSERT INTO iot_alarm_rule (rule_name, product_id, device_id, identifier, operator, threshold, level, message, silence_sec, status, create_time)
SELECT '湿度过低', p.id, NULL, 'humidity', 'LT', 20, 1, '湿度低于 20%，纸张类货品有静电与变形风险', 300, 1, NOW()
FROM iot_product p WHERE p.product_key = 'env-sensor' AND p.del_flag = 0
  AND NOT EXISTS (SELECT 1 FROM iot_alarm_rule r WHERE r.rule_name = '湿度过低' AND r.del_flag = 0);
