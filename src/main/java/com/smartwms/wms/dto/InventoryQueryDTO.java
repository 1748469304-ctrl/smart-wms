package com.smartwms.wms.dto;

import com.smartwms.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryQueryDTO extends PageQuery {
    /** 商品编码或名称模糊 */
    private String skuKeyword;
    /** 库位编码模糊 */
    private String locationCode;
    /** 仅看低库存（商品维度：全库位合计数量 ≤ 安全库存阈值） */
    private Boolean lowStockOnly;
}
