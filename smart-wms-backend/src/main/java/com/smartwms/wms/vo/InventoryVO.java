package com.smartwms.wms.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InventoryVO {

    private Long id;

    private Long skuId;

    private String skuCode;

    private String skuName;

    private String unit;

    private Long locationId;

    private String locationCode;

    private Integer quantity;

    /** 商品安全库存阈值 */
    private Integer safetyStock;

    /** 是否低库存（商品维度：全库位合计数量 ≤ 安全库存阈值 且 safetyStock > 0，与工作台口径一致） */
    private Boolean lowStock;

    private Integer version;

    private LocalDateTime updateTime;
}
