package com.xingchen.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xingchen.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 出库单主表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_outbound_order")
public class WmsOutboundOrder extends BaseEntity {

    private String orderNo;

    private Long warehouseId;

    private String customer;

    private LocalDateTime bizTime;

    /** 0待发货 1已发货 2已取消 */
    private Integer status;

    private Integer totalQty;

    private String remark;
}
