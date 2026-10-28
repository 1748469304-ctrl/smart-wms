# 数据库 ER 图（10 张表）

数据库未使用物理外键（互联网项目常见做法，关联一致性由应用事务保证），下图表达逻辑关系。
Mermaid 源码可直接渲染导出，字段定义以 `xingchen-wms-backend/src/main/resources/sql/schema.sql` 为准。

```mermaid
erDiagram
    sys_user ||--o{ wms_inbound_order : "操作(create_by)"
    sys_user ||--o{ wms_outbound_order : "操作(create_by)"
    wms_warehouse ||--o{ wms_location : "包含"
    wms_warehouse ||--o{ wms_inbound_order : "入库到"
    wms_warehouse ||--o{ wms_outbound_order : "出库自"
    wms_sku ||--o{ wms_inbound_detail : "入库明细"
    wms_sku ||--o{ wms_outbound_detail : "出库明细"
    wms_sku ||--o{ wms_inventory : "持有库存"
    wms_sku ||--o{ wms_stock_record : "流水"
    wms_location ||--o{ wms_inbound_detail : "目标库位"
    wms_location ||--o{ wms_outbound_detail : "拣货库位"
    wms_location ||--o{ wms_inventory : "存放于"
    wms_location ||--o{ wms_stock_record : "流水库位"
    wms_inbound_order ||--o{ wms_inbound_detail : "主从"
    wms_outbound_order ||--o{ wms_outbound_detail : "主从"

    sys_user {
        bigint id PK
        varchar username UK
        varchar password "BCrypt"
        varchar role "ADMIN/KEEPER"
        tinyint status
        tinyint del_flag
    }
    wms_warehouse {
        bigint id PK
        varchar warehouse_code UK
        varchar warehouse_name
        varchar address
        tinyint status
    }
    wms_sku {
        bigint id PK
        varchar sku_code UK
        varchar sku_name
        varchar category
        varchar spec
        varchar unit
        varchar barcode
        tinyint status
        tinyint del_flag
    }
    wms_location {
        bigint id PK
        bigint warehouse_id FK
        varchar location_code UK
        varchar zone
        varchar row_no
        varchar shelf_no
        int capacity
        tinyint status
    }
    wms_inbound_order {
        bigint id PK
        varchar order_no UK
        bigint warehouse_id FK
        varchar supplier
        datetime biz_time
        tinyint status "0待上架1已上架2取消"
        int total_qty
    }
    wms_inbound_detail {
        bigint id PK
        bigint order_id FK
        bigint sku_id FK
        bigint location_id FK
        int plan_qty
        int actual_qty
    }
    wms_outbound_order {
        bigint id PK
        varchar order_no UK
        bigint warehouse_id FK
        varchar customer
        datetime biz_time
        tinyint status "0待发货1已发货2取消"
        int total_qty
    }
    wms_outbound_detail {
        bigint id PK
        bigint order_id FK
        bigint sku_id FK
        bigint location_id FK
        int plan_qty
        int actual_qty
    }
    wms_inventory {
        bigint id PK
        bigint sku_id FK
        bigint location_id FK
        int quantity
        int version "乐观锁"
        unique key UK_sku_location
    }
    wms_stock_record {
        bigint id PK
        varchar biz_type "IN/OUT"
        varchar order_no "来源单号"
        bigint sku_id FK
        bigint location_id FK
        int change_qty "带方向"
        int balance_qty "变动后余额"
        varchar operator
        datetime create_time
    }
```

## 设计要点

- **唯一约束**：`wms_inventory` 的 `UK(sku_id, location_id)` 保证同一商品同一库位只有一条库存，是 upsert 与防重的基础；业务编码（sku_code/location_code/order_no）均建唯一键。
- **乐观锁**：`wms_inventory.version` 配合实体 `@Version`，每次出入库变动 +1。
- **逻辑删除**：除流水表外全部业务表带 `del_flag`，流水表只追加不修改不删除，满足台账审计要求。
- **审计字段**：BaseEntity 统一 id/create_time/update_time/create_by/update_by/del_flag，由 MyMetaObjectHandler 自动填充。
- **对账关系**：任意 `(sku_id, location_id)` 的实时库存 = 该键下全部 `wms_stock_record.change_qty` 之和；最终一条流水的 balance_qty 即当前库存。
