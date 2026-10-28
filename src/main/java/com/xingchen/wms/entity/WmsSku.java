package com.xingchen.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xingchen.wms.common.entity.BaseEntity;
import jakarta.validation.constraints.NotBlank;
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

    /** 1启用 0停用 */
    private Integer status;

    private String remark;
}
