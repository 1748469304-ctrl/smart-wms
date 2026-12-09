package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 入库单明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_inbound_detail")
public class WmsInboundDetail extends BaseEntity {

    private Long orderId;

    private Long skuId;

    private Long locationId;

    private Integer planQty;

    private Integer actualQty;

    /** 已收货数量 */
    private Integer receivedQty;

    /** 已上架数量 */
    private Integer putQty;
}
