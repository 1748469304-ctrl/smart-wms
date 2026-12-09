package com.smartwms.wms.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class InboundOrderVO {

    private Long id;

    private String orderNo;

    private Long warehouseId;

    private String supplier;

    private LocalDateTime bizTime;

    private Integer status;

    private Integer totalQty;

    private String remark;

    private LocalDateTime createTime;

    private List<InboundDetailVO> details;

    private Long ownerId;

    private String ownerName;

    private Long dockId;

    private String dockName;

    private Integer receivedQty;
}
