package com.smartwms.wms.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 口岸（仓库装卸作业口/月台）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_dock")
public class WmsDock extends BaseEntity {
    /** 所属仓库 */
    private Long warehouseId;

    /** 口岸编码 */
    private String dockCode;

    /** 口岸名称 */
    private String dockName;

    /** 1收货口 2发货口 3双向 */
    private Integer dockType;

    /** 1启用 0停用 */
    private Integer status;

    private String remark;

}
