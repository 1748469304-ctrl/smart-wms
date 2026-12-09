package com.smartwms.wms.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class OutboundOrderVO {

    private Long id;

    private String orderNo;

    private Long warehouseId;

    private String customer;

    private LocalDateTime bizTime;

    private Integer status;

    private Integer totalQty;

    private String remark;

    private LocalDateTime createTime;

    private List<OutboundDetailVO> details;

    private Long ownerId;

    private String ownerName;

    private Long dockId;

    private String dockName;

    private String carrier;

    private Long waveId;

    private String waveNo;

    private Integer pickedQty;

    private java.util.List<com.smartwms.wms.entity.WmsPackage> packages;
}
