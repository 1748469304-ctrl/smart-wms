package com.xingchen.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xingchen.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 出库单明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_outbound_detail")
public class WmsOutboundDetail extends BaseEntity {

    private Long orderId;

    private Long skuId;

    private Long locationId;

    private Integer planQty;

    private Integer actualQty;
}
