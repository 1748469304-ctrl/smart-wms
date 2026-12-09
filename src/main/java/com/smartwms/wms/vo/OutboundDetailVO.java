package com.smartwms.wms.vo;

import lombok.Data;

@Data
public class OutboundDetailVO {

    private Long detailId;

    private Long skuId;

    private String skuCode;

    private String skuName;

    private String unit;

    private Long locationId;

    private String locationCode;

    private Integer planQty;

    private Integer actualQty;

    private Integer pickedQty;

    private Integer packedQty;
}
