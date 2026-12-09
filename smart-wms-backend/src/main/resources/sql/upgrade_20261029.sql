-- ============================================================
-- 智能仓储管理系统 增量升级脚本 2026-10-29
-- 适用：已按 schema.sql + data.sql 初始化过的存量数据库（无需重建库）
-- 新增：盘点单模块（2 张表）+ 商品安全库存字段
-- ============================================================
USE smart_wms;

-- 1. 商品主档增加安全库存阈值
ALTER TABLE wms_sku
    ADD COLUMN safety_stock INT NOT NULL DEFAULT 0 COMMENT '安全库存阈值(库存≤该值预警)' AFTER barcode;

-- 2. 盘点单主表
CREATE TABLE IF NOT EXISTS wms_stocktake (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    stocktake_no   VARCHAR(40)  NOT NULL COMMENT '盘点单号',
    warehouse_id   BIGINT       NOT NULL DEFAULT 1 COMMENT '所属仓库',
    status         TINYINT      NOT NULL DEFAULT 0 COMMENT '0待盘点 1已盘点待审核 2已审核 3已取消',
    total_diff_qty INT          NOT NULL DEFAULT 0 COMMENT '差异合计(盘盈为正 盘亏为负)',
    remark         VARCHAR(255)           DEFAULT NULL,
    audit_time     DATETIME               DEFAULT NULL COMMENT '审核时间',
    audit_by       VARCHAR(64)            DEFAULT NULL COMMENT '审核人',
    create_time    DATETIME               DEFAULT NULL,
    update_time    DATETIME               DEFAULT NULL,
    create_by      VARCHAR(64)            DEFAULT NULL,
    update_by      VARCHAR(64)            DEFAULT NULL,
    del_flag       TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_stocktake_no (stocktake_no),
    KEY idx_stocktake_status (status)
) ENGINE = InnoDB COMMENT ='盘点单';

-- 3. 盘点单明细
CREATE TABLE IF NOT EXISTS wms_stocktake_detail (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    stocktake_id BIGINT NOT NULL COMMENT '盘点单ID',
    sku_id       BIGINT NOT NULL COMMENT '商品ID',
    location_id  BIGINT NOT NULL COMMENT '库位ID',
    book_qty     INT    NOT NULL DEFAULT 0 COMMENT '账面数量(建单时快照)',
    count_qty    INT             DEFAULT NULL COMMENT '实盘数量',
    diff_qty     INT    NOT NULL DEFAULT 0 COMMENT '差异=实盘-账面',
    create_time  DATETIME DEFAULT NULL,
    update_time  DATETIME DEFAULT NULL,
    create_by    VARCHAR(64) DEFAULT NULL,
    update_by    VARCHAR(64) DEFAULT NULL,
    del_flag     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_st_detail_take (stocktake_id),
    KEY idx_st_detail_sku (sku_id)
) ENGINE = InnoDB COMMENT ='盘点单明细';

-- 4. 库存流水类型注释补充（PD 盘点调整）
ALTER TABLE wms_stock_record
    MODIFY COLUMN biz_type VARCHAR(8) NOT NULL COMMENT 'IN入库 OUT出库 PD盘点调整';

-- 5. 种子数据：给演示商品设置安全库存阈值（便于演示低库存预警）
UPDATE wms_sku SET safety_stock = 10 WHERE sku_code = 'SKU1001';
UPDATE wms_sku SET safety_stock = 10 WHERE sku_code = 'SKU1002';
UPDATE wms_sku SET safety_stock = 25 WHERE sku_code = 'SKU1003';
UPDATE wms_sku SET safety_stock = 15 WHERE sku_code = 'SKU1004';
UPDATE wms_sku SET safety_stock =  5 WHERE sku_code = 'SKU1005';
UPDATE wms_sku SET safety_stock = 10 WHERE sku_code = 'SKU1006';
