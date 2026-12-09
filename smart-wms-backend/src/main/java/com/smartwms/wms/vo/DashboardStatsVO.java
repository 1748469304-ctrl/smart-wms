package com.smartwms.wms.vo;

import lombok.Data;

import java.util.List;

/**
 * 工作台看板数据
 */
@Data
public class DashboardStatsVO implements java.io.Serializable {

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

    /** 低库存商品数（按商品汇总 ≤ 安全库存） */
    private Long lowStockCount;

    /** 低库存商品清单（TOP10） */
    private List<LowStockVO> lowStockList;

    /** 分类库存占比 */
    private List<CategoryStockVO> categoryStock;

    /** 库存 TOP10 商品 */
    private List<TopStockVO> topStockSkus;

    @Data
    public static class DayTrendVO implements java.io.Serializable {
        private String date;
        private Long inbound;
        private Long outbound;
    }

    @Data
    public static class LowStockVO implements java.io.Serializable {
        private String skuCode;
        private String skuName;
        private Long totalQty;
        private Integer safetyStock;
    }

    @Data
    public static class CategoryStockVO implements java.io.Serializable {
        private String category;
        private Long qty;
    }

    @Data
    public static class TopStockVO implements java.io.Serializable {
        private String skuCode;
        private String skuName;
        private Long qty;
    }
}
