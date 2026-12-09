package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品主档
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_sku")
public class WmsSku extends BaseEntity {

    /** 商品编码 */
    @NotBlank(message = "商品编码不能为空")
    private String skuCode;

    /** 商品名称 */
    @NotBlank(message = "商品名称不能为空")
    private String skuName;

    /** 分类 */
    private String category;

    /** 规格型号 */
    private String spec;

    /** 计量单位 */
    private String unit;

    /** 条码 */
    private String barcode;

    /** 安全库存阈值(库存≤该值预警) */
    @PositiveOrZero(message = "安全库存不能为负数")
    private Integer safetyStock;

    /** 1启用 0停用 */
    private Integer status;

    private String remark;

    /** 所属货主 */
    private Long ownerId;

    /** ABC 分类（A/B/C，按出库频次划分） */
    private String abcClass;

    /** 长(cm) */
    private java.math.BigDecimal lengthCm;

    /** 宽(cm) */
    private java.math.BigDecimal widthCm;

    /** 高(cm) */
    private java.math.BigDecimal heightCm;

    /** 单件重量(kg) */
    private java.math.BigDecimal weightKg;

    /** 商品图片地址 */
    private String imageUrl;
}
