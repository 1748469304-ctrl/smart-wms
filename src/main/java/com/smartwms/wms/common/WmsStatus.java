package com.smartwms.wms.common;

/**
 * 单据状态常量。取值与数据库列注释、前端状态字典保持一致。
 * 入库/出库沿用原有 0/1/2 取值以保证存量数据与已有接口兼容，新增的中间状态使用 3/4/5。
 */
public final class WmsStatus {

    private WmsStatus() {
    }

    /** 入库单：0待收货 3已收货待上架 1已上架 2已取消 */
    public static final int INBOUND_PENDING_RECEIVE = 0;
    public static final int INBOUND_PUTTING = 3;
    public static final int INBOUND_DONE = 1;
    public static final int INBOUND_CANCELLED = 2;

    /** 出库单：0待拣货 3拣货中 4待打包 5待发货(已打包) 1已发货 2已取消 */
    public static final int OUTBOUND_PENDING_PICK = 0;
    public static final int OUTBOUND_PICKING = 3;
    public static final int OUTBOUND_PENDING_PACK = 4;
    public static final int OUTBOUND_PENDING_SHIP = 5;
    public static final int OUTBOUND_SHIPPED = 1;
    public static final int OUTBOUND_CANCELLED = 2;

    /** 波次：0待拣货 1拣货中 2已完成 3已取消 */
    public static final int WAVE_PENDING = 0;
    public static final int WAVE_PICKING = 1;
    public static final int WAVE_DONE = 2;
    public static final int WAVE_CANCELLED = 3;

    /** 拣货任务：0待拣 1已拣 2缺货 */
    public static final int TASK_PENDING = 0;
    public static final int TASK_PICKED = 1;
    public static final int TASK_SHORTAGE = 2;

    /** 调拨单：0待执行 1已完成 2已取消 */
    public static final int TRANSFER_PENDING = 0;
    public static final int TRANSFER_DONE = 1;
    public static final int TRANSFER_CANCELLED = 2;

    /** 收货暂存库位编码（收货与上架分离时的中转库位） */
    public static final String STAGE_IN_LOCATION = "STAGE-IN";
}
