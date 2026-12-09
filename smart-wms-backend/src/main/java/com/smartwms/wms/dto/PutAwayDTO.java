package com.smartwms.wms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

/** 上架入参：按明细行指定实际上架库位与数量 */
@Data
public class PutAwayDTO {

    @NotEmpty(message = "上架明细不能为空")
    @Valid
    private List<Line> lines;

    @Data
    public static class Line {
        @NotNull(message = "明细行不能为空")
        private Long detailId;

        /** 实际上架库位，不传则使用计划库位 */
        private Long locationId;

        @NotNull(message = "上架数量不能为空")
        @Positive(message = "上架数量必须大于 0")
        private Integer putQty;
    }
}
