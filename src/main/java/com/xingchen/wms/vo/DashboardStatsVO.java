package com.xingchen.wms.vo;

import lombok.Data;

import java.util.List;

/**
 * 工作台看板数据
 */
@Data
public class DashboardStatsVO {

    /** 商品档案数 */
    private Long skuCount;

    /** 库位数 */
    private Long locationCount;

    /** 在库库存总件数 */
    private Long totalStock;

    /** 今日新建入库单数 */
    private Long todayInbound;

    /** 今日新建出库单数 */
    private Long todayOutbound;

    /** 待上架入库单数 */
    private Long pendingInbound;

    /** 待发货出库单数 */
    private Long pendingOutbound;

    /** 近 7 天出入库趋势 */
    private List<DayTrendVO> trend;

    @Data
    public static class DayTrendVO {
        private String date;
        private Long inbound;
        private Long outbound;
    }
}
