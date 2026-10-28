package com.xingchen.wms.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 入库单创建/修改入参
 */
@Data
public class InboundOrderDTO {

    private Long id;

    private Long warehouseId;

    private String supplier;

    private String remark;

    @NotEmpty(message = "入库明细不能为空")
    private List<Line> lines;

    @Data
    public static class Line {
        private Long skuId;
        private Long locationId;
        private Integer planQty;
    }
}
