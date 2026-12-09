package com.smartwms.wms.service.impl;

import com.smartwms.wms.mapper.DashboardMapper;
import com.smartwms.wms.service.DashboardService;
import com.smartwms.wms.vo.DashboardStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final DashboardMapper dashboardMapper;

    @Override
    /** 看板聚合查询，结果缓存 30 秒；Redis 异常时由 CacheErrorHandler 兜底直接查库 */
    @org.springframework.cache.annotation.Cacheable(cacheNames = "dashboardStats", key = "'stats'")
    public DashboardStatsVO getStats() {
        DashboardStatsVO vo = new DashboardStatsVO();
        // 7 项卡片指标一次聚合查询取回（原实现为 7 次独立查询）
        Map<String, Object> summary = dashboardMapper.countSummary();
        vo.setSkuCount(num(summary, "sku_count"));
        vo.setLocationCount(num(summary, "location_count"));
        vo.setTotalStock(num(summary, "total_stock"));
        vo.setTodayInbound(num(summary, "today_inbound"));
        vo.setTodayOutbound(num(summary, "today_outbound"));
        vo.setPendingInbound(num(summary, "pending_inbound"));
        vo.setPendingOutbound(num(summary, "pending_outbound"));

        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(6);
        Map<String, DashboardStatsVO.DayTrendVO> dayMap = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            String d = start.plusDays(i).format(DAY_FMT);
            DashboardStatsVO.DayTrendVO t = new DashboardStatsVO.DayTrendVO();
            t.setDate(d);
            t.setInbound(0L);
            t.setOutbound(0L);
            dayMap.put(d, t);
        }
        fill(dayMap, dashboardMapper.countInboundByDay(start), true);
        fill(dayMap, dashboardMapper.countOutboundByDay(start), false);
        vo.setTrend(List.copyOf(dayMap.values()));

        // 低库存预警（商品级：汇总库存 ≤ 安全库存）
        vo.setLowStockCount(dashboardMapper.countLowStock());
        vo.setLowStockList(dashboardMapper.listLowStock().stream().map(row -> {
            DashboardStatsVO.LowStockVO lv = new DashboardStatsVO.LowStockVO();
            lv.setSkuCode(String.valueOf(row.get("sku_code")));
            lv.setSkuName(String.valueOf(row.get("sku_name")));
            lv.setSafetyStock(((Number) row.get("safety_stock")).intValue());
            lv.setTotalQty(((Number) row.get("total_qty")).longValue());
            return lv;
        }).toList());

        // 分类库存占比
        vo.setCategoryStock(dashboardMapper.sumStockByCategory().stream().map(row -> {
            DashboardStatsVO.CategoryStockVO cv = new DashboardStatsVO.CategoryStockVO();
            cv.setCategory(String.valueOf(row.get("category")));
            cv.setQty(((Number) row.get("qty")).longValue());
            return cv;
        }).toList());

        // 库存 TOP10
        vo.setTopStockSkus(dashboardMapper.topStockSkus().stream().map(row -> {
            DashboardStatsVO.TopStockVO tv = new DashboardStatsVO.TopStockVO();
            tv.setSkuCode(String.valueOf(row.get("sku_code")));
            tv.setSkuName(String.valueOf(row.get("sku_name")));
            tv.setQty(((Number) row.get("qty")).longValue());
            return tv;
        }).toList());

        return vo;
    }

    private Long num(Map<String, Object> row, String key) {
        Object v = row == null ? null : row.get(key);
        return v == null ? 0L : ((Number) v).longValue();
    }

    private void fill(Map<String, DashboardStatsVO.DayTrendVO> dayMap,
                      List<Map<String, Object>> rows, boolean inbound) {
        for (Map<String, Object> row : rows) {
            String d = String.valueOf(row.get("d"));
            long c = ((Number) row.get("c")).longValue();
            DashboardStatsVO.DayTrendVO t = dayMap.get(d);
            if (t != null) {
                if (inbound) {
                    t.setInbound(c);
                } else {
                    t.setOutbound(c);
                }
            }
        }
    }
}
