package com.xingchen.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xingchen.wms.common.entity.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库位主档
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_location")
public class WmsLocation extends BaseEntity {

    private Long warehouseId;

    /** 库位编码 */
    @NotBlank(message = "库位编码不能为空")
    private String locationCode;

    /** 库区 */
    private String zone;

    /** 排 */
    private String rowNo;

    /** 架/层 */
    private String shelfNo;

    /** 容量(件)，0 表示不限 */
    @PositiveOrZero(message = "库位容量不能为负数")
    private Integer capacity;

    /** 1启用 0停用 */
    private Integer status;

    private String remark;
}
