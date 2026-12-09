package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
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

    /** 已拣数量 */
    private Integer pickedQty;

    /** 已打包数量 */
    private Integer packedQty;
}
