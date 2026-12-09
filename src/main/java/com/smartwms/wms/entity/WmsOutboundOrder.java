package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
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

    private Long ownerId;

    /** 发货口岸 */
    private Long dockId;

    /** 承运商 */
    private String carrier;

    /** 所属波次 */
    private Long waveId;

    /** 已拣数量汇总（明细 picked_qty 之和，非数据库列） */
    @TableField(exist = false)
    private Integer pickedQty;
}
