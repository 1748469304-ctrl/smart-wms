package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 盘点单明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_stocktake_detail")
public class WmsStocktakeDetail extends BaseEntity {

    private Long stocktakeId;

    private Long skuId;

    private Long locationId;

    /** 账面数量(建单时快照) */
    private Integer bookQty;

    /** 实盘数量 */
    private Integer countQty;

    /** 差异 = 实盘 - 账面 */
    private Integer diffQty;
}
