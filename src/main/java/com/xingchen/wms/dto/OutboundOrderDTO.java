package com.xingchen.wms.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 出库单创建入参
 */
@Data
public class OutboundOrderDTO {

    private Long id;

    private Long warehouseId;

    private String customer;

    private String remark;

    @NotEmpty(message = "出库明细不能为空")
    private List<Line> lines;

    @Data
    public static class Line {
        private Long skuId;
        private Long locationId;
        private Integer planQty;
    }
}
