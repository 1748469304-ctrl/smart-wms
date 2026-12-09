package com.smartwms.wms.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 波次
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_wave")
public class WmsWave extends BaseEntity {
    /** 波次号 */
    private String waveNo;

    /** 所属仓库 */
    private Long warehouseId;

    /** 发货口岸 */
    private Long dockId;

    /** 0待拣货 1拣货中 2已完成 3已取消 */
    private Integer status;

    /** 出库单数 */
    private Integer orderCount;

    /** 应拣总数量 */
    private Integer totalQty;

    private String remark;

}
