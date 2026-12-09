package com.smartwms.wms.dto;

import com.smartwms.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class StockRecordQueryDTO extends PageQuery {
    /** IN / OUT */
    private String bizType;
    private String orderNo;
    private String skuKeyword;
}
