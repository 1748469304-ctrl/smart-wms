package com.smartwms.wms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 盘点实盘录入：按明细 ID 更新实盘数量
 */
@Data
public class StocktakeCountDTO {

    @NotEmpty(message = "实盘录入不能为空")
    @Valid
    private List<Line> lines;

    @Data
    public static class Line {
        @NotNull(message = "明细ID不能为空")
        private Long detailId;

        @NotNull(message = "实盘数量不能为空")
        @Min(value = 0, message = "实盘数量不能小于 0")
        private Integer countQty;
    }
}
