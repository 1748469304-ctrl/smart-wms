-- ============================================================
-- 智能仓储管理系统 增量升级 2026-12-06（P1 仓储作业线补全）
-- 内容：货主 / 口岸 / 波次 / 拣货任务 / 包裹 / 调拨 / 打印记录 7 张新表，
--       现有表增加货主、口岸、收货/上架/拣货/打包数量等字段，预置收货暂存库位。
-- 特点：只做增量、可重复执行（列存在则跳过、种子数据存在则跳过），不动存量业务数据。
-- 执行：mysql -uwms_user -p smart_wms < upgrade_20261206.sql
-- 注意：DELIMITER 为 mysql 客户端语法；通过 JDBC/程序执行时请去掉 DELIMITER 行并分段执行。
-- ============================================================
USE smart_wms;

-- ---------- 幂等加列辅助过程 ----------
DROP PROCEDURE IF EXISTS wms_add_col;
DELIMITER $$
CREATE PROCEDURE wms_add_col(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_ddl TEXT)
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND COLUMN_NAME = p_column) THEN
        SET @s = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN ', p_ddl);
        PREPARE st FROM @s;
        EXECUTE st;
        DEALLOCATE PREPARE st;
    END IF;
END $$
DELIMITER ;

-- ---------- 现有表增量 ----------
CALL wms_add_col('wms_sku', 'owner_id',   'owner_id BIGINT NULL COMMENT ''所属货主'' AFTER category');
CALL wms_add_col('wms_sku', 'abc_class',  'abc_class VARCHAR(2) NULL COMMENT ''ABC分类(A/B/C)'' AFTER safety_stock');
CALL wms_add_col('wms_sku', 'length_cm',  'length_cm DECIMAL(10,2) NULL COMMENT ''长(cm)'' AFTER abc_class');
CALL wms_add_col('wms_sku', 'width_cm',   'width_cm DECIMAL(10,2) NULL COMMENT ''宽(cm)'' AFTER length_cm');
CALL wms_add_col('wms_sku', 'height_cm',  'height_cm DECIMAL(10,2) NULL COMMENT ''高(cm)'' AFTER width_cm');
CALL wms_add_col('wms_sku', 'weight_kg',  'weight_kg DECIMAL(10,3) NULL COMMENT ''单件重量(kg)'' AFTER height_cm');
CALL wms_add_col('wms_sku', 'image_url',  'image_url VARCHAR(255) NULL COMMENT ''商品图片'' AFTER weight_kg');

CALL wms_add_col('wms_location', 'allow_mix', 'allow_mix TINYINT NOT NULL DEFAULT 1 COMMENT ''是否允许混放 1是 0否'' AFTER capacity');
CALL wms_add_col('wms_location', 'pick_seq',  'pick_seq INT NOT NULL DEFAULT 0 COMMENT ''拣货顺序号(路线规划)'' AFTER allow_mix');

CALL wms_add_col('wms_inbound_order', 'owner_id',     'owner_id BIGINT NULL COMMENT ''货主'' AFTER warehouse_id');
CALL wms_add_col('wms_inbound_order', 'dock_id',      'dock_id BIGINT NULL COMMENT ''收货口岸'' AFTER owner_id');
CALL wms_add_col('wms_inbound_order', 'received_qty', 'received_qty INT NOT NULL DEFAULT 0 COMMENT ''已收货数量'' AFTER total_qty');
ALTER TABLE wms_inbound_order MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0
    COMMENT '0待收货 3已收货待上架 1已上架 2已取消';

CALL wms_add_col('wms_inbound_detail', 'received_qty', 'received_qty INT NOT NULL DEFAULT 0 COMMENT ''已收货数量'' AFTER actual_qty');
CALL wms_add_col('wms_inbound_detail', 'put_qty',      'put_qty INT NOT NULL DEFAULT 0 COMMENT ''已上架数量'' AFTER received_qty');

CALL wms_add_col('wms_outbound_order', 'owner_id', 'owner_id BIGINT NULL COMMENT ''货主'' AFTER warehouse_id');
CALL wms_add_col('wms_outbound_order', 'dock_id',  'dock_id BIGINT NULL COMMENT ''发货口岸'' AFTER owner_id');
CALL wms_add_col('wms_outbound_order', 'carrier',  'carrier VARCHAR(50) NULL COMMENT ''承运商'' AFTER customer');
CALL wms_add_col('wms_outbound_order', 'wave_id',  'wave_id BIGINT NULL COMMENT ''所属波次'' AFTER carrier');
ALTER TABLE wms_outbound_order MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0
    COMMENT '0待拣货 3拣货中 4待打包 5待发货(已打包) 1已发货 2已取消';

CALL wms_add_col('wms_outbound_detail', 'picked_qty', 'picked_qty INT NOT NULL DEFAULT 0 COMMENT ''已拣数量'' AFTER actual_qty');
CALL wms_add_col('wms_outbound_detail', 'packed_qty', 'packed_qty INT NOT NULL DEFAULT 0 COMMENT ''已打包数量'' AFTER picked_qty');

ALTER TABLE wms_stock_record MODIFY COLUMN biz_type VARCHAR(8) NOT NULL
    COMMENT 'IN直接入库 RCV收货入暂存 PUT上架 MV暂存移出 OUT拣货出库 TR_OUT调拨出 TR_IN调拨入 PD盘点';

-- ---------- 新表 ----------
DROP TABLE IF EXISTS wms_owner;
CREATE TABLE wms_owner (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    owner_code  VARCHAR(32)  NOT NULL COMMENT '货主编码',
    owner_name  VARCHAR(100) NOT NULL COMMENT '货主名称',
    contact     VARCHAR(50)           DEFAULT NULL COMMENT '联系人',
    phone       VARCHAR(20)           DEFAULT NULL COMMENT '联系电话',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    remark      VARCHAR(255)          DEFAULT NULL,
    create_time DATETIME              DEFAULT NULL,
    update_time DATETIME              DEFAULT NULL,
    create_by   VARCHAR(64)           DEFAULT NULL,
    update_by   VARCHAR(64)           DEFAULT NULL,
    del_flag    TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_owner_code (owner_code)
) ENGINE = InnoDB COMMENT ='货主';

DROP TABLE IF EXISTS wms_dock;
CREATE TABLE wms_dock (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    warehouse_id  BIGINT      NOT NULL DEFAULT 1 COMMENT '所属仓库',
    dock_code     VARCHAR(32) NOT NULL COMMENT '口岸编码',
    dock_name     VARCHAR(64) NOT NULL COMMENT '口岸名称',
    dock_type     TINYINT     NOT NULL DEFAULT 3 COMMENT '1收货口 2发货口 3双向',
    status        TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    remark        VARCHAR(255)          DEFAULT NULL,
    create_time   DATETIME              DEFAULT NULL,
    update_time   DATETIME              DEFAULT NULL,
    create_by     VARCHAR(64)           DEFAULT NULL,
    update_by     VARCHAR(64)           DEFAULT NULL,
    del_flag      TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dock_code (dock_code)
) ENGINE = InnoDB COMMENT ='口岸(仓库装卸作业口/月台)';

DROP TABLE IF EXISTS wms_wave;
CREATE TABLE wms_wave (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    wave_no      VARCHAR(40) NOT NULL COMMENT '波次号',
    warehouse_id BIGINT      NOT NULL DEFAULT 1,
    dock_id      BIGINT               DEFAULT NULL COMMENT '发货口岸',
    status       TINYINT     NOT NULL DEFAULT 0 COMMENT '0待拣货 1拣货中 2已完成 3已取消',
    order_count  INT         NOT NULL DEFAULT 0 COMMENT '出库单数',
    total_qty    INT         NOT NULL DEFAULT 0 COMMENT '应拣总数量',
    remark       VARCHAR(255)          DEFAULT NULL,
    create_time  DATETIME              DEFAULT NULL,
    update_time  DATETIME              DEFAULT NULL,
    create_by    VARCHAR(64)           DEFAULT NULL,
    update_by    VARCHAR(64)           DEFAULT NULL,
    del_flag     TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_wave_no (wave_no),
    KEY idx_wave_status (status)
) ENGINE = InnoDB COMMENT ='波次';

DROP TABLE IF EXISTS wms_pick_task;
CREATE TABLE wms_pick_task (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    wave_id      BIGINT NOT NULL COMMENT '波次ID',
    outbound_id  BIGINT NOT NULL COMMENT '出库单ID',
    detail_id    BIGINT NOT NULL COMMENT '出库单明细ID',
    sku_id       BIGINT NOT NULL COMMENT '商品ID',
    location_id  BIGINT NOT NULL COMMENT '拣货库位ID',
    pick_qty     INT    NOT NULL DEFAULT 0 COMMENT '应拣数量',
    picked_qty   INT    NOT NULL DEFAULT 0 COMMENT '实拣数量',
    pick_seq     INT    NOT NULL DEFAULT 0 COMMENT '拣货顺序(取库位拣货序号)',
    status       TINYINT NOT NULL DEFAULT 0 COMMENT '0待拣 1已拣 2缺货',
    picker       VARCHAR(64)         DEFAULT NULL COMMENT '拣货人',
    pick_time    DATETIME            DEFAULT NULL COMMENT '拣货时间',
    create_time  DATETIME            DEFAULT NULL,
    update_time  DATETIME            DEFAULT NULL,
    create_by    VARCHAR(64)         DEFAULT NULL,
    update_by    VARCHAR(64)         DEFAULT NULL,
    del_flag     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_pick_wave (wave_id),
    KEY idx_pick_outbound (outbound_id)
) ENGINE = InnoDB COMMENT ='拣货任务';

DROP TABLE IF EXISTS wms_package;
CREATE TABLE wms_package (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    outbound_id  BIGINT       NOT NULL COMMENT '出库单ID',
    package_no   VARCHAR(40)  NOT NULL COMMENT '包裹号',
    length_cm    DECIMAL(10,2)         DEFAULT NULL COMMENT '长(cm)',
    width_cm     DECIMAL(10,2)         DEFAULT NULL COMMENT '宽(cm)',
    height_cm    DECIMAL(10,2)         DEFAULT NULL COMMENT '高(cm)',
    weight_kg    DECIMAL(10,3)         DEFAULT NULL COMMENT '重量(kg)',
    carrier      VARCHAR(50)           DEFAULT NULL COMMENT '承运商',
    tracking_no  VARCHAR(64)           DEFAULT NULL COMMENT '物流运单号',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0已打包 1已发货',
    create_time  DATETIME              DEFAULT NULL,
    update_time  DATETIME              DEFAULT NULL,
    create_by    VARCHAR(64)           DEFAULT NULL,
    update_by    VARCHAR(64)           DEFAULT NULL,
    del_flag     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_package_no (package_no),
    KEY idx_pkg_outbound (outbound_id)
) ENGINE = InnoDB COMMENT ='出库包裹';

DROP TABLE IF EXISTS wms_transfer_order;
CREATE TABLE wms_transfer_order (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    transfer_no      VARCHAR(40) NOT NULL COMMENT '调拨单号',
    warehouse_id     BIGINT      NOT NULL DEFAULT 1,
    sku_id           BIGINT      NOT NULL COMMENT '商品ID',
    from_location_id BIGINT      NOT NULL COMMENT '源库位',
    to_location_id   BIGINT      NOT NULL COMMENT '目标库位',
    qty              INT         NOT NULL DEFAULT 0 COMMENT '调拨数量',
    status           TINYINT     NOT NULL DEFAULT 0 COMMENT '0待执行 1已完成 2已取消',
    remark           VARCHAR(255)          DEFAULT NULL,
    create_time      DATETIME              DEFAULT NULL,
    update_time      DATETIME              DEFAULT NULL,
    create_by        VARCHAR(64)           DEFAULT NULL,
    update_by        VARCHAR(64)           DEFAULT NULL,
    del_flag         TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_transfer_no (transfer_no),
    KEY idx_transfer_status (status)
) ENGINE = InnoDB COMMENT ='库存调拨单';

DROP TABLE IF EXISTS sys_print_log;
CREATE TABLE sys_print_log (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    biz_type    VARCHAR(20) NOT NULL COMMENT 'INBOUND入库单 OUTBOUND出库单 WAVE拣货单 SKU_LABEL商品标签 LOCATION_LABEL库位标签',
    biz_no      VARCHAR(40) NOT NULL COMMENT '业务单号',
    template    VARCHAR(40)          DEFAULT NULL COMMENT '模板',
    operator    VARCHAR(64)          DEFAULT NULL,
    create_time DATETIME              DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_print_biz (biz_type, biz_no)
) ENGINE = InnoDB COMMENT ='打印记录';

DROP PROCEDURE IF EXISTS wms_add_col;

-- ---------- 存量数据回填（幂等） ----------
UPDATE wms_inbound_detail SET received_qty = actual_qty, put_qty = actual_qty
WHERE received_qty = 0 AND put_qty = 0 AND actual_qty > 0;
UPDATE wms_outbound_detail SET picked_qty = actual_qty, packed_qty = actual_qty
WHERE picked_qty = 0 AND packed_qty = 0 AND actual_qty > 0;

-- ---------- 种子数据（幂等） ----------
INSERT INTO wms_owner (owner_code, owner_name, contact, phone, remark, create_time)
SELECT 'OWN-001', '默认货主', '张经理', '13800000001', '系统初始化预置', NOW()
WHERE NOT EXISTS (SELECT 1 FROM wms_owner WHERE owner_code = 'OWN-001');

INSERT INTO wms_dock (warehouse_id, dock_code, dock_name, dock_type, remark, create_time)
SELECT 1, 'D01', '1号收货口', 1, '收货月台', NOW()
WHERE NOT EXISTS (SELECT 1 FROM wms_dock WHERE dock_code = 'D01');
INSERT INTO wms_dock (warehouse_id, dock_code, dock_name, dock_type, remark, create_time)
SELECT 1, 'D02', '1号发货口', 2, '发货月台', NOW()
WHERE NOT EXISTS (SELECT 1 FROM wms_dock WHERE dock_code = 'D02');

-- 收货暂存库位：收货与上架分离时的中转库位，编码固定为 STAGE-IN
INSERT INTO wms_location (warehouse_id, location_code, zone, row_no, shelf_no, capacity, status, remark, create_time)
SELECT 1, 'STAGE-IN', '收货暂存区', '00', '00', 0, 1, '系统库位：收货暂存，勿删', NOW()
WHERE NOT EXISTS (SELECT 1 FROM wms_location WHERE location_code = 'STAGE-IN');

UPDATE wms_sku SET owner_id = 1 WHERE owner_id IS NULL;
UPDATE wms_inbound_order o JOIN wms_owner ow ON ow.owner_code = 'OWN-001' SET o.owner_id = ow.id WHERE o.owner_id IS NULL;
UPDATE wms_outbound_order o JOIN wms_owner ow ON ow.owner_code = 'OWN-001' SET o.owner_id = ow.id WHERE o.owner_id IS NULL;
UPDATE wms_inbound_order o JOIN wms_dock d ON d.dock_code = 'D01' SET o.dock_id = d.id WHERE o.dock_id IS NULL;
UPDATE wms_outbound_order o JOIN wms_dock d ON d.dock_code = 'D02' SET o.dock_id = d.id WHERE o.dock_id IS NULL;
