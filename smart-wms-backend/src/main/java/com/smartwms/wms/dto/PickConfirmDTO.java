package com.smartwms.wms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import lombok.Data;

/** 拣货确认入参 */
@Data
public class PickConfirmDTO {

    /** 实拣数量，0 表示缺货 */
    @NotNull(message = "实拣数量不能为空")
    @Min(value = 0, message = "实拣数量不能为负")
    private Integer pickedQty;
}
