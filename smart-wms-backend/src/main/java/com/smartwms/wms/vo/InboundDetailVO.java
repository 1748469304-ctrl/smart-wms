package com.smartwms.wms.vo;

import lombok.Data;

@Data
public class InboundDetailVO {

    private Long detailId;

    private Long skuId;

    private String skuCode;

    private String skuName;

    private String unit;

    private Long locationId;

    private String locationCode;

    private Integer planQty;

    private Integer actualQty;

    private Integer receivedQty;

    private Integer putQty;
}
