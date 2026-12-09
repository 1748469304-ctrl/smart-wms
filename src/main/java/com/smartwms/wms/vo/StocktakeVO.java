package com.smartwms.wms.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 盘点单（含明细）详情
 */
@Data
public class StocktakeVO {

    private Long id;

    private String stocktakeNo;

    private Long warehouseId;

    /** 0待盘点 1已盘点待审核 2已审核 3已取消 */
    private Integer status;

    /** 差异合计 */
    private Integer totalDiffQty;

    private String remark;

    private String createBy;

    private LocalDateTime createTime;

    private LocalDateTime auditTime;

    private String auditBy;

    private List<StocktakeDetailVO> details;
}
