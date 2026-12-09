package com.smartwms.wms.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/** 创建波次入参 */
@Data
public class WaveCreateDTO {

    @NotEmpty(message = "请选择要加入波次的出库单")
    private List<Long> outboundIds;

    /** 发货口岸，可空 */
    private Long dockId;

    private String remark;
}
