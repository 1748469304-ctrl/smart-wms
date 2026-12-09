package com.smartwms.wms.vo;

import lombok.Data;

/**
 * 盘点单明细（含商品/库位冗余展示字段）
 */
@Data
public class StocktakeDetailVO {

    private Long detailId;

    private Long skuId;

    private String skuCode;

    private String skuName;

    private String unit;

    private Long locationId;

    private String locationCode;

    /** 账面数量 */
    private Integer bookQty;

    /** 实盘数量 */
    private Integer countQty;

    /** 差异 = 实盘 - 账面 */
    private Integer diffQty;
}
