package com.xingchen.wms.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StockRecordVO {

    private Long id;

    private String bizType;

    private String orderNo;

    private Long skuId;

    private String skuCode;

    private String skuName;

    private Long locationId;

    private String locationCode;

    private Integer changeQty;

    private Integer balanceQty;

    private String operator;

    private LocalDateTime createTime;
}
