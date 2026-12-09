-- ============================================================
-- 智能仓储管理系统 建表脚本  MySQL 8.0  utf8mb4
-- ============================================================
CREATE DATABASE IF NOT EXISTS smart_wms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE smart_wms;

-- ---------- 系统用户 ----------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt密码',
    real_name   VARCHAR(50)           DEFAULT NULL COMMENT '姓名',
    role        VARCHAR(20)  NOT NULL DEFAULT 'KEEPER' COMMENT '角色 ADMIN/KEEPER',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
    create_time DATETIME              DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME              DEFAULT NULL COMMENT '更新时间',
    create_by   VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    update_by   VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    del_flag    TINYINT      NOT NULL DEFAULT 0 COMMENT '删除标记 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB COMMENT ='系统用户';

-- ---------- 仓库 ----------
DROP TABLE IF EXISTS wms_warehouse;
CREATE TABLE wms_warehouse (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    warehouse_code VARCHAR(32) NOT NULL COMMENT '仓库编码',
    warehouse_name VARCHAR(64) NOT NULL COMMENT '仓库名称',
    address        VARCHAR(200)         DEFAULT NULL COMMENT '仓库地址',
    status         TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    remark         VARCHAR(255)         DEFAULT NULL,
    create_time    DATETIME             DEFAULT NULL,
    update_time    DATETIME             DEFAULT NULL,
    create_by      VARCHAR(64)          DEFAULT NULL,
    update_by      VARCHAR(64)          DEFAULT NULL,
    del_flag       TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_warehouse_code (warehouse_code)
) ENGINE = InnoDB COMMENT ='仓库';

-- ---------- 商品主档 ----------
DROP TABLE IF EXISTS wms_sku;
CREATE TABLE wms_sku (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    sku_code    VARCHAR(50)  NOT NULL COMMENT '商品编码',
    sku_name    VARCHAR(100) NOT NULL COMMENT '商品名称',
    category    VARCHAR(50)            DEFAULT NULL COMMENT '分类',
    spec        VARCHAR(100)           DEFAULT NULL COMMENT '规格型号',
    unit        VARCHAR(20)            DEFAULT NULL COMMENT '计量单位',
    barcode     VARCHAR(50)            DEFAULT NULL COMMENT '条码',
    safety_stock INT        NOT NULL DEFAULT 0 COMMENT '安全库存阈值(库存≤该值预警)',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    remark      VARCHAR(255)           DEFAULT NULL,
    create_time DATETIME               DEFAULT NULL,
    update_time DATETIME               DEFAULT NULL,
    create_by   VARCHAR(64)            DEFAULT NULL,
    update_by   VARCHAR(64)            DEFAULT NULL,
    del_flag    TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sku_code (sku_code),
    KEY idx_sku_name (sku_name)
) ENGINE = InnoDB COMMENT ='商品主档';

-- ---------- 库位主档 ----------
DROP TABLE IF EXISTS wms_location;
CREATE TABLE wms_location (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    warehouse_id  BIGINT      NOT NULL DEFAULT 1 COMMENT '所属仓库',
    location_code VARCHAR(32) NOT NULL COMMENT '库位编码',
    zone          VARCHAR(32)          DEFAULT NULL COMMENT '库区',
    row_no        VARCHAR(16)          DEFAULT NULL COMMENT '排',
    shelf_no      VARCHAR(16)          DEFAULT NULL COMMENT '架/层',
    capacity      INT         NOT NULL DEFAULT 0 COMMENT '容量(件)',
    status        TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    remark        VARCHAR(255)         DEFAULT NULL,
    create_time   DATETIME             DEFAULT NULL,
    update_time   DATETIME             DEFAULT NULL,
    create_by     VARCHAR(64)          DEFAULT NULL,
    update_by     VARCHAR(64)          DEFAULT NULL,
    del_flag      TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_location_code (location_code),
    KEY idx_loc_warehouse (warehouse_id)
) ENGINE = InnoDB COMMENT ='库位主档';

-- ---------- 入库单主表 ----------
DROP TABLE IF EXISTS wms_inbound_order;
CREATE TABLE wms_inbound_order (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    order_no     VARCHAR(40)  NOT NULL COMMENT '入库单号',
    warehouse_id BIGINT       NOT NULL DEFAULT 1,
    supplier     VARCHAR(100)          DEFAULT NULL COMMENT '供应商',
    biz_time     DATETIME              DEFAULT NULL COMMENT '业务时间',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0待上架 1已上架 2已取消',
    total_qty    INT          NOT NULL DEFAULT 0 COMMENT '总数量',
    remark       VARCHAR(255)          DEFAULT NULL,
    create_time  DATETIME              DEFAULT NULL,
    update_time  DATETIME              DEFAULT NULL,
    create_by    VARCHAR(64)           DEFAULT NULL,
    update_by    VARCHAR(64)           DEFAULT NULL,
    del_flag     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_inbound_no (order_no),
    KEY idx_inbound_status (status)
) ENGINE = InnoDB COMMENT ='入库单';

-- ---------- 入库单明细 ----------
DROP TABLE IF EXISTS wms_inbound_detail;
CREATE TABLE wms_inbound_detail (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    order_id    BIGINT NOT NULL COMMENT '入库单ID',
    sku_id      BIGINT NOT NULL COMMENT '商品ID',
    location_id BIGINT NOT NULL COMMENT '目标库位ID',
    plan_qty    INT    NOT NULL DEFAULT 0 COMMENT '计划数量',
    actual_qty  INT    NOT NULL DEFAULT 0 COMMENT '实际上架数量',
    create_time DATETIME DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    create_by   VARCHAR(64) DEFAULT NULL,
    update_by   VARCHAR(64) DEFAULT NULL,
    del_flag    TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_in_detail_order (order_id)
) ENGINE = InnoDB COMMENT ='入库单明细';

-- ---------- 出库单主表 ----------
DROP TABLE IF EXISTS wms_outbound_order;
CREATE TABLE wms_outbound_order (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    order_no     VARCHAR(40)  NOT NULL COMMENT '出库单号',
    warehouse_id BIGINT       NOT NULL DEFAULT 1,
    customer     VARCHAR(100)          DEFAULT NULL COMMENT '客户',
    biz_time     DATETIME              DEFAULT NULL COMMENT '业务时间',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0待发货 1已发货 2已取消',
    total_qty    INT          NOT NULL DEFAULT 0 COMMENT '总数量',
    remark       VARCHAR(255)          DEFAULT NULL,
    create_time  DATETIME              DEFAULT NULL,
    update_time  DATETIME              DEFAULT NULL,
    create_by    VARCHAR(64)           DEFAULT NULL,
    update_by    VARCHAR(64)           DEFAULT NULL,
    del_flag     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_outbound_no (order_no),
    KEY idx_outbound_status (status)
) ENGINE = InnoDB COMMENT ='出库单';

-- ---------- 出库单明细 ----------
DROP TABLE IF EXISTS wms_outbound_detail;
CREATE TABLE wms_outbound_detail (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    order_id    BIGINT NOT NULL COMMENT '出库单ID',
    sku_id      BIGINT NOT NULL COMMENT '商品ID',
    location_id BIGINT NOT NULL COMMENT '拣货库位ID',
    plan_qty    INT    NOT NULL DEFAULT 0 COMMENT '计划数量',
    actual_qty  INT    NOT NULL DEFAULT 0 COMMENT '实发数量',
    create_time DATETIME DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    create_by   VARCHAR(64) DEFAULT NULL,
    update_by   VARCHAR(64) DEFAULT NULL,
    del_flag    TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_out_detail_order (order_id)
) ENGINE = InnoDB COMMENT ='出库单明细';

-- ---------- 实时库存 ----------
DROP TABLE IF EXISTS wms_inventory;
CREATE TABLE wms_inventory (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    sku_id      BIGINT NOT NULL COMMENT '商品ID',
    location_id BIGINT NOT NULL COMMENT '库位ID',
    quantity    INT    NOT NULL DEFAULT 0 COMMENT '库存数量',
    version     INT    NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    create_time DATETIME DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    create_by   VARCHAR(64) DEFAULT NULL,
    update_by   VARCHAR(64) DEFAULT NULL,
    del_flag    TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sku_location (sku_id, location_id),
    KEY idx_inv_sku (sku_id)
) ENGINE = InnoDB COMMENT ='实时库存';

-- ---------- 库存流水 ----------
DROP TABLE IF EXISTS wms_stock_record;
CREATE TABLE wms_stock_record (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    biz_type    VARCHAR(8) NOT NULL COMMENT 'IN入库 OUT出库 PD盘点',
    order_no    VARCHAR(40) NOT NULL COMMENT '来源单号',
    sku_id      BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    change_qty  INT    NOT NULL COMMENT '变动数量(带方向)',
    balance_qty INT    NOT NULL COMMENT '变动后该库位余额',
    operator    VARCHAR(64) DEFAULT NULL COMMENT '操作人',
    create_time DATETIME DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_record_sku_time (sku_id, create_time),
    KEY idx_record_order (order_no)
) ENGINE = InnoDB COMMENT ='库存流水台账';

-- ---------- 盘点单主表 ----------
DROP TABLE IF EXISTS wms_stocktake;
CREATE TABLE wms_stocktake (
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

-- ---------- 盘点单明细 ----------
DROP TABLE IF EXISTS wms_stocktake_detail;
CREATE TABLE wms_stocktake_detail (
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
