# 数据库 ER 图（26 张表）

数据库未使用物理外键（互联网项目常见做法，关联一致性由应用事务保证），下图表达逻辑关系。
Mermaid 源码可直接渲染导出，字段定义以 `smart-wms-backend/src/main/resources/sql/schema.sql` 为准。

2026-12-06 新增 14 张表（见文末「新增表」一节），字段定义在 `upgrade_20261206.sql`、`upgrade_20261206_iot.sql`、`upgrade_20261206_p4.sql`。

> 2026-12-09 精简时未删除数据库表：物联网、调拨和开放请求相关表仅保留历史数据，当前后端不再提供对应功能；新部署无需执行物联网升级脚本。

```mermaid
erDiagram
    sys_user ||--o{ wms_inbound_order : "操作(create_by)"
    sys_user ||--o{ wms_outbound_order : "操作(create_by)"
    sys_user ||--o{ wms_stocktake : "操作/审核(create_by/audit_by)"
    wms_warehouse ||--o{ wms_location : "包含"
    wms_warehouse ||--o{ wms_inbound_order : "入库到"
    wms_warehouse ||--o{ wms_outbound_order : "出库自"
    wms_warehouse ||--o{ wms_stocktake : "盘点于"
    wms_sku ||--o{ wms_inbound_detail : "入库明细"
    wms_sku ||--o{ wms_outbound_detail : "出库明细"
    wms_sku ||--o{ wms_inventory : "持有库存"
    wms_sku ||--o{ wms_stock_record : "流水"
    wms_sku ||--o{ wms_stocktake_detail : "盘点明细"
    wms_location ||--o{ wms_inbound_detail : "目标库位"
    wms_location ||--o{ wms_outbound_detail : "拣货库位"
    wms_location ||--o{ wms_inventory : "存放于"
    wms_location ||--o{ wms_stock_record : "流水库位"
    wms_location ||--o{ wms_stocktake_detail : "盘点库位"
    wms_inbound_order ||--o{ wms_inbound_detail : "主从"
    wms_outbound_order ||--o{ wms_outbound_detail : "主从"
    wms_stocktake ||--o{ wms_stocktake_detail : "主从"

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
        int safety_stock "安全库存阈值"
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
        varchar biz_type "IN/OUT/PD"
        varchar order_no "来源单号"
        bigint sku_id FK
        bigint location_id FK
        int change_qty "带方向"
        int balance_qty "变动后余额"
        varchar operator
        datetime create_time
    }
    wms_stocktake {
        bigint id PK
        varchar stocktake_no UK
        bigint warehouse_id FK
        tinyint status "0待盘点1待审核2已审核3取消"
        int total_diff_qty "差异合计"
        varchar remark
        datetime audit_time
        varchar audit_by
    }
    wms_stocktake_detail {
        bigint id PK
        bigint stocktake_id FK
        bigint sku_id FK
        bigint location_id FK
        int book_qty "账面快照"
        int count_qty "实盘数量"
        int diff_qty "差异=实盘-账面"
    }
```

## 设计要点

- **唯一约束**：`wms_inventory` 的 `UK(sku_id, location_id)` 保证同一商品同一库位只有一条库存，是 upsert 与防重的基础；业务编码（sku_code/location_code/order_no/stocktake_no）均建唯一键。
- **乐观锁**：`wms_inventory.version` 配合实体 `@Version`，每次出入库/盘点调整变动 +1。
- **逻辑删除**：除流水表外全部业务表带 `del_flag`，流水表只追加不修改不删除，满足台账审计要求。
- **审计字段**：BaseEntity 统一 id/create_time/update_time/create_by/update_by/del_flag，由 MyMetaObjectHandler 自动填充；盘点单另有 audit_time/audit_by 记录审核留痕。
- **对账关系**：任意 `(sku_id, location_id)` 的实时库存 = 该键下全部 `wms_stock_record.change_qty` 之和（IN/OUT/PD 全类型）；最终一条流水的 balance_qty 即当前库存。
- **盘点闭环**：盘点明细快照账面数 → 实盘差异 → 审核通过时按 diff 调整库存并写 PD 流水，差异为 0 的行不写流水，不破坏对账关系。

## 新增表（2026-12-06，共 14 张）

| 分组 | 表 | 说明 |
|---|---|---|
| 仓储作业线 | `wms_owner` | 货主档案；入库单、出库单增加货主字段 |
|  | `wms_dock` | 口岸（装卸作业口）；波次记录发货口岸 |
|  | `wms_wave` | 波次主表，状态 0 待拣货 / 1 拣货中 / 2 已完成 / 3 已取消 |
|  | `wms_pick_task` | 拣货任务，按波次与出库单明细生成，`pick_seq` 为库位拣货顺序 |
|  | `wms_package` | 出库包裹，记录承运商与运单号 |
|  | `wms_transfer_order` | 库存调拨单 |
|  | `sys_print_log` | 打印记录 |
| 物联网 | `iot_product` | 产品（物模型） |
|  | `iot_device` | 设备，关联产品与安装库位，保存设备密钥与最新上报值 |
|  | `iot_alarm_rule` | 告警规则（属性、比较方式、阈值、级别、静默期）；可绑定到产品或指定设备 |
|  | `iot_alarm_record` | 告警记录与处理信息 |
|  | `iot_telemetry` | 遥测数据，保留 30 天 |
| 集成与通知 | `sys_open_request` | 开放接口请求记录，用于 `X-Request-Id` 幂等 |
|  | `sys_notification` | 站内通知 |

```mermaid
erDiagram
    wms_owner ||--o{ wms_inbound_order : "归属"
    wms_owner ||--o{ wms_outbound_order : "归属"
    wms_dock ||--o{ wms_wave : "发货口岸"
    wms_wave ||--o{ wms_pick_task : "包含"
    wms_outbound_order ||--o{ wms_pick_task : "生成拣货任务"
    wms_outbound_order ||--o{ wms_package : "打包"
    iot_product ||--o{ iot_device : "产品下的设备"
    iot_device ||--o{ iot_telemetry : "上报"
    iot_device ||--o{ iot_alarm_record : "产生"
    iot_alarm_rule ||--o{ iot_alarm_record : "触发"
    iot_product ||--o{ iot_alarm_rule : "规则适用范围"
```

补充说明：

- 新表同样不建物理外键，关联一致性由应用事务保证；入库与出库单沿用原有 0 / 1 / 2 状态值，新增的中间状态使用 3 / 4 / 5。
- `iot_telemetry` 只追加，由定时任务按保留天数删除；`sys_open_request` 以请求号唯一索引保证幂等。
