package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存流水台账（只追加，不做逻辑删除）
 */
@Data
@TableName("wms_stock_record")
public class WmsStockRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** IN 入库 / OUT 出库 */
    private String bizType;

    private String orderNo;

    private Long skuId;

    private Long locationId;

    /** 带方向的变动数量 */
    private Integer changeQty;

    /** 变动后该库位余额 */
    private Integer balanceQty;

    private String operator;

    private LocalDateTime createTime;
}
