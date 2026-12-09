package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 入库单主表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_inbound_order")
public class WmsInboundOrder extends BaseEntity {

    private String orderNo;

    private Long warehouseId;

    private String supplier;

    private LocalDateTime bizTime;

    /** 0待上架 1已上架 2已取消 */
    private Integer status;

    private Integer totalQty;

    private String remark;

    private Long ownerId;

    /** 收货口岸 */
    private Long dockId;

    /** 已收货数量 */
    private Integer receivedQty;
}
