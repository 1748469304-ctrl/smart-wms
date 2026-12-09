package com.smartwms.wms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 新建盘点单：选择 商品+库位 库存行，账面数量由服务端快照
 */
@Data
public class StocktakeCreateDTO {

    private Long warehouseId;

    @NotEmpty(message = "盘点明细不能为空")
    @Valid
    private List<Line> lines;

    private String remark;

    @Data
    public static class Line {
        @NotNull(message = "商品不能为空")
        private Long skuId;

        @NotNull(message = "库位不能为空")
        private Long locationId;
    }
}
