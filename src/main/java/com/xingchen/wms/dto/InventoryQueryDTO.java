package com.xingchen.wms.dto;

import com.xingchen.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryQueryDTO extends PageQuery {
    /** 商品编码或名称模糊 */
    private String skuKeyword;
    /** 库位编码模糊 */
    private String locationCode;
}
