package com.smartwms.wms.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 出库包裹
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_package")
public class WmsPackage extends BaseEntity {
    /** 出库单ID */
    private Long outboundId;

    /** 包裹号 */
    private String packageNo;

    /** 长(cm) */
    private java.math.BigDecimal lengthCm;

    /** 宽(cm) */
    private java.math.BigDecimal widthCm;

    /** 高(cm) */
    private java.math.BigDecimal heightCm;

    /** 重量(kg) */
    private java.math.BigDecimal weightKg;

    /** 承运商 */
    private String carrier;

    /** 物流运单号 */
    private String trackingNo;

    /** 0已打包 1已发货 */
    private Integer status;

}
