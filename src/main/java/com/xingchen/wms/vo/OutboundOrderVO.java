package com.xingchen.wms.vo;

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
}
