package com.smartwms.wms.dto;

import com.smartwms.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class StocktakeQueryDTO extends PageQuery {
    /** 盘点单号模糊 */
    private String stocktakeNo;
    /** 0待盘点 1已盘点待审核 2已审核 3已取消 */
    private Integer status;
}
