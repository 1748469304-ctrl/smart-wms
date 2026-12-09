package com.smartwms.wms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
    @Valid
    private List<Line> lines;

    @Data
    public static class Line {
        @NotNull(message = "明细商品不能为空")
        private Long skuId;

        @NotNull(message = "明细库位不能为空")
        private Long locationId;

        @NotNull(message = "出库数量不能为空")
        @Positive(message = "出库数量必须大于 0")
        private Integer planQty;
    }

    private Long ownerId;

    private Long dockId;

    private String carrier;
}
