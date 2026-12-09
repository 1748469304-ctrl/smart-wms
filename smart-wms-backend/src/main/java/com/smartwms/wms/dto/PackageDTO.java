package com.smartwms.wms.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 打包入参 */
@Data
public class PackageDTO {

    private BigDecimal lengthCm;

    private BigDecimal widthCm;

    private BigDecimal heightCm;

    private BigDecimal weightKg;

    private String carrier;

    /** 物流运单号 */
    @Size(max = 64, message = "运单号不能超过 64 个字符")
    private String trackingNo;
}
