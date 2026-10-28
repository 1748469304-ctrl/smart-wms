package com.xingchen.wms.vo;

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

    private Integer version;

    private LocalDateTime updateTime;
}
