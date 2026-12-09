package com.smartwms.wms.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 拣货任务
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("wms_pick_task")
public class WmsPickTask extends BaseEntity {
    /** 波次ID */
    private Long waveId;

    /** 出库单ID */
    private Long outboundId;

    /** 出库单明细ID */
    private Long detailId;

    /** 商品ID */
    private Long skuId;

    /** 拣货库位ID */
    private Long locationId;

    /** 应拣数量 */
    private Integer pickQty;

    /** 实拣数量 */
    private Integer pickedQty;

    /** 拣货顺序(取库位拣货序号) */
    private Integer pickSeq;

    /** 0待拣 1已拣 2缺货 */
    private Integer status;

    /** 拣货人 */
    private String picker;

    /** 拣货时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime pickTime;

}
