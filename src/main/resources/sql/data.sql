-- ============================================================
-- 智能仓储管理系统 演示种子数据 MySQL 8.0  utf8mb4
-- 前置：先执行 schema.sql 建表
-- 特性：
--   1. 业务时间相对当前日期生成，工作台近 7 天趋势始终有数据
--   2. 实时库存 = 库存流水累计余额，可直接对账
--   3. 演示账号 admin/123456、keeper/123456（应用启动时 DataInitializer 也会兜底补建）
-- 重跑：先重新执行 schema.sql 清空，再执行本脚本
-- ============================================================
USE smart_wms;

SET @now := NOW();
SET @d0 := CURDATE();
SET @d1 := DATE_SUB(CURDATE(), INTERVAL 1 DAY);
SET @d2 := DATE_SUB(CURDATE(), INTERVAL 2 DAY);
SET @d3 := DATE_SUB(CURDATE(), INTERVAL 3 DAY);
SET @d4 := DATE_SUB(CURDATE(), INTERVAL 4 DAY);
SET @d5 := DATE_SUB(CURDATE(), INTERVAL 5 DAY);
SET @d6 := DATE_SUB(CURDATE(), INTERVAL 6 DAY);

-- 单号（按业务日期生成，避免与 create_time 不一致）
SET @in1 := CONCAT('IN', DATE_FORMAT(@d6, '%Y%m%d'), '001');
SET @in2 := CONCAT('IN', DATE_FORMAT(@d5, '%Y%m%d'), '001');
SET @in3 := CONCAT('IN', DATE_FORMAT(@d4, '%Y%m%d'), '002');
SET @in4 := CONCAT('IN', DATE_FORMAT(@d3, '%Y%m%d'), '001');
SET @in5 := CONCAT('IN', DATE_FORMAT(@d1, '%Y%m%d'), '001');
SET @in6 := CONCAT('IN', DATE_FORMAT(@d0, '%Y%m%d'), '002');
SET @out1 := CONCAT('OUT', DATE_FORMAT(@d4, '%Y%m%d'), '001');
SET @out2 := CONCAT('OUT', DATE_FORMAT(@d2, '%Y%m%d'), '001');
SET @out3 := CONCAT('OUT', DATE_FORMAT(@d0, '%Y%m%d'), '001');
SET @out4 := CONCAT('OUT', DATE_FORMAT(@d0, '%Y%m%d'), '002');

-- ---------- 用户（BCrypt: 123456） ----------
INSERT INTO sys_user (id, username, password, real_name, role, status, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, 'admin',  '$2a$10$CGc5ghzOPXzzZhrm2XCxbOuf2mbjN1iIM62Bz4BOSBwA9lKhtVNbu', '系统管理员', 'ADMIN',  1, @now, @now, 'system', 'system', 0),
    (2, 'keeper', '$2a$10$CGc5ghzOPXzzZhrm2XCxbOuf2mbjN1iIM62Bz4BOSBwA9lKhtVNbu', '仓管员',     'KEEPER', 1, @now, @now, 'system', 'system', 0);

-- ---------- 仓库 ----------
INSERT INTO wms_warehouse (id, warehouse_code, warehouse_name, address, status, remark, create_time, update_time, create_by, update_by, del_flag)
VALUES (1, 'WH001', '中心仓', '武汉市洪山区物流园 1 号库', 1, '默认演示仓库', @now, @now, 'system', 'system', 0);

-- ---------- 商品主档 ----------
INSERT INTO wms_sku (id, sku_code, sku_name, category, spec, unit, barcode, safety_stock, status, remark, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, 'SKU1001', 'A4打印纸',   '办公用品', '70g/500张',    '箱', '6901001', 10, 1, NULL, @now, @now, 'system', 'system', 0),
    (2, 'SKU1002', '油性记号笔', '办公用品', '粗头黑色',      '盒', '6901002', 10, 1, NULL, @now, @now, 'system', 'system', 0),
    (3, 'SKU1003', '无线鼠标',   '电子外设', '2.4G静音',     '个', '6901003', 25, 1, NULL, @now, @now, 'system', 'system', 0),
    (4, 'SKU1004', '机械键盘',   '电子外设', '87键青轴',      '个', '6901004', 15, 1, NULL, @now, @now, 'system', 'system', 0),
    (5, 'SKU1005', '彩色便签本', '办公用品', '3x3四色',       '本', '6901005',  5, 1, NULL, @now, @now, 'system', 'system', 0),
    (6, 'SKU1006', '标准订书机', '办公用品', '12号',          '台', '6901006', 10, 0, '已停用，演示停用态', @now, @now, 'system', 'system', 0);

-- ---------- 库位主档 ----------
INSERT INTO wms_location (id, warehouse_id, location_code, zone, row_no, shelf_no, capacity, status, remark, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, 1, 'A-01-01', 'A办公区', 'A排', '1架', 500, 1, NULL, @now, @now, 'system', 'system', 0),
    (2, 1, 'A-01-02', 'A办公区', 'A排', '2架', 500, 1, NULL, @now, @now, 'system', 'system', 0),
    (3, 1, 'B-01-01', 'B电子区', 'B排', '1架', 300, 1, NULL, @now, @now, 'system', 'system', 0),
    (4, 1, 'B-01-02', 'B电子区', 'B排', '2架', 300, 1, NULL, @now, @now, 'system', 'system', 0);

-- ---------- 入库单（4 已上架 / 1 已取消 / 1 待上架） ----------
INSERT INTO wms_inbound_order (id, order_no, warehouse_id, supplier, biz_time, status, total_qty, remark, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, @in1, 1, '晨光文具武汉总代理', @d6, 1, 50, NULL, @d6, @d6, 'keeper', 'keeper', 0),
    (2, @in2, 1, '罗技华中分销仓',       @d5, 1, 70, NULL, @d5, @d5, 'keeper', 'keeper', 0),
    (3, @in3, 1, '临时供应商',           NULL, 2, 30, '供应商缺货取消', @d4, @d4, 'keeper', 'keeper', 0),
    (4, @in4, 1, '得力办公直营',         @d3, 1, 45, NULL, @d3, @d3, 'keeper', 'keeper', 0),
    (5, @in5, 1, '晨光文具武汉总代理', @d1, 1, 30, NULL, @d1, @d1, 'keeper', 'keeper', 0),
    (6, @in6, 1, '得力办公直营',         NULL, 0, 20, '待收货上架', @d0, @d0, 'keeper', 'keeper', 0);

INSERT INTO wms_inbound_detail (id, order_id, sku_id, location_id, plan_qty, actual_qty, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, 1, 1, 1, 50, 50, @d6, @d6, 'keeper', 'keeper', 0),
    (2, 2, 3, 3, 30, 30, @d5, @d5, 'keeper', 'keeper', 0),
    (3, 2, 5, 2, 40, 40, @d5, @d5, 'keeper', 'keeper', 0),
    (4, 3, 6, 2, 30,  0, @d4, @d4, 'keeper', 'keeper', 0),
    (5, 4, 4, 4, 20, 20, @d3, @d3, 'keeper', 'keeper', 0),
    (6, 4, 2, 2, 25, 25, @d3, @d3, 'keeper', 'keeper', 0),
    (7, 5, 1, 1, 30, 30, @d1, @d1, 'keeper', 'keeper', 0),
    (8, 6, 2, 2, 20,  0, @d0, @d0, 'keeper', 'keeper', 0);

-- ---------- 出库单（2 已发货 / 1 今日已发货 / 1 待发货） ----------
INSERT INTO wms_outbound_order (id, order_no, warehouse_id, customer, biz_time, status, total_qty, remark, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, @out1, 1, '光谷创意设计有限公司', @d4, 1, 20, NULL, @d4, @d4, 'keeper', 'keeper', 0),
    (2, @out2, 1, '街道口电商直播间',     @d2, 1, 25, NULL, @d2, @d2, 'keeper', 'keeper', 0),
    (3, @out3, 1, '未来科技城研发中心',   @d0, 1, 50, NULL, @d0, @d0, 'keeper', 'keeper', 0),
    (4, @out4, 1, '光谷创意设计有限公司', NULL, 0,  5, '待拣货发货', @d0, @d0, 'keeper', 'keeper', 0);

INSERT INTO wms_outbound_detail (id, order_id, sku_id, location_id, plan_qty, actual_qty, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, 1, 1, 1, 20, 20, @d4, @d4, 'keeper', 'keeper', 0),
    (2, 2, 3, 3, 10, 10, @d2, @d2, 'keeper', 'keeper', 0),
    (3, 2, 5, 2, 15, 15, @d2, @d2, 'keeper', 'keeper', 0),
    (4, 3, 1, 1, 40, 40, @d0, @d0, 'keeper', 'keeper', 0),
    (5, 3, 4, 4, 10, 10, @d0, @d0, 'keeper', 'keeper', 0),
    (6, 4, 3, 3,  5,  0, @d0, @d0, 'keeper', 'keeper', 0);

-- ---------- 实时库存（余额与下方流水严格一致，version=该库位变动次数） ----------
INSERT INTO wms_inventory (id, sku_id, location_id, quantity, version, create_time, update_time, create_by, update_by, del_flag)
VALUES
    (1, 1, 1, 20, 4, @d6, @d0, 'system', 'keeper', 0),  -- A4打印纸：50-20+30-40
    (2, 3, 3, 20, 2, @d5, @d2, 'system', 'keeper', 0),  -- 无线鼠标：30-10
    (3, 5, 2, 25, 2, @d5, @d2, 'system', 'keeper', 0),  -- 便签本：40-15
    (4, 4, 4, 10, 2, @d3, @d0, 'system', 'keeper', 0),  -- 机械键盘：20-10
    (5, 2, 2, 25, 1, @d3, @d3, 'system', 'keeper', 0);  -- 记号笔：25

-- ---------- 库存流水（只追加，按时间顺序，余额逐笔结转） ----------
INSERT INTO wms_stock_record (biz_type, order_no, sku_id, location_id, change_qty, balance_qty, operator, create_time)
VALUES
    ('IN',  @in1,   1, 1,  50, 50, 'keeper', @d6),
    ('IN',  @in2,   3, 3,  30, 30, 'keeper', @d5),
    ('IN',  @in2,   5, 2,  40, 40, 'keeper', @d5),
    ('OUT', @out1,  1, 1, -20, 30, 'keeper', @d4),
    ('IN',  @in4,   4, 4,  20, 20, 'keeper', @d3),
    ('IN',  @in4,   2, 2,  25, 25, 'keeper', @d3),
    ('OUT', @out2,  3, 3, -10, 20, 'keeper', @d2),
    ('OUT', @out2,  5, 2, -15, 25, 'keeper', @d2),
    ('IN',  @in5,   1, 1,  30, 60, 'keeper', @d1),
    ('OUT', @out3,  1, 1, -40, 20, 'keeper', @d0),
    ('OUT', @out3,  4, 4, -10, 10, 'keeper', @d0);

-- ---------- 盘点单（1 张已审核、差异为 0 的演示盘点；差异 0 不产生盘点流水，不影响对账） ----------
SET @pd1 := CONCAT('PD', DATE_FORMAT(@d1, '%Y%m%d'), '001');
INSERT INTO wms_stocktake (id, stocktake_no, warehouse_id, status, total_diff_qty, remark, audit_time, audit_by, create_time, update_time, create_by, update_by, del_flag)
VALUES (1, @pd1, 1, 2, 0, '月度例行盘点（差异为 0）', @d1, 'admin', @d1, @d1, 'keeper', 'admin', 0);

INSERT INTO wms_stocktake_detail (id, stocktake_id, sku_id, location_id, book_qty, count_qty, diff_qty, create_time, update_time, create_by, update_by, del_flag)
VALUES (1, 1, 1, 1, 20, 20, 0, @d1, @d1, 'keeper', 'keeper', 0),
       (2, 1, 4, 4, 10, 10, 0, @d1, @d1, 'keeper', 'keeper', 0);
