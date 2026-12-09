package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 盘点单
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_stocktake")
public class WmsStocktake extends BaseEntity {

    /** 盘点单号 */
    private String stocktakeNo;

    private Long warehouseId;

    /** 0待盘点 1已盘点待审核 2已审核 3已取消 */
    private Integer status;

    /** 差异合计(盘盈为正 盘亏为负) */
    private Integer totalDiffQty;

    private String remark;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 审核人 */
    private String auditBy;
}
