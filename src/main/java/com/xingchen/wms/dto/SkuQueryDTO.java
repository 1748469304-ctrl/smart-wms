package com.xingchen.wms.dto;

import com.xingchen.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SkuQueryDTO extends PageQuery {
    private String skuCode;
    private String skuName;
    private Integer status;
}
