package com.smartwms.wms.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 货主
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_owner")
public class WmsOwner extends BaseEntity {
    /** 货主编码 */
    private String ownerCode;

    /** 货主名称 */
    private String ownerName;

    /** 联系人 */
    private String contact;

    /** 联系电话 */
    private String phone;

    /** 1启用 0停用 */
    private Integer status;

    private String remark;

}
