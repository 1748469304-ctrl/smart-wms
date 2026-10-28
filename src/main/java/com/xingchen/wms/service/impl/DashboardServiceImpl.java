package com.xingchen.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingchen.wms.entity.WmsInboundOrder;
import com.xingchen.wms.entity.WmsLocation;
import com.xingchen.wms.entity.WmsOutboundOrder;
import com.xingchen.wms.entity.WmsSku;
import com.xingchen.wms.mapper.DashboardMapper;
import com.xingchen.wms.mapper.WmsInboundOrderMapper;
import com.xingchen.wms.mapper.WmsLocationMapper;
import com.xingchen.wms.mapper.WmsOutboundOrderMapper;
import com.xingchen.wms.mapper.WmsSkuMapper;
import com.xingchen.wms.service.DashboardService;
import com.xingchen.wms.vo.DashboardStatsVO;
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
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final WmsInboundOrderMapper inboundOrderMapper;
    private final WmsOutboundOrderMapper outboundOrderMapper;

    @Override
    public DashboardStatsVO getStats() {
        DashboardStatsVO vo = new DashboardStatsVO();
        vo.setSkuCount(skuMapper.selectCount(null));
        vo.setLocationCount(locationMapper.selectCount(null));
        vo.setTotalStock(dashboardMapper.sumStockQuantity());

        vo.setTodayInbound(inboundOrderMapper.selectCount(
                new LambdaQueryWrapper<WmsInboundOrder>().apply("DATE(create_time) = CURDATE()")));
        vo.setTodayOutbound(outboundOrderMapper.selectCount(
                new LambdaQueryWrapper<WmsOutboundOrder>().apply("DATE(create_time) = CURDATE()")));
        vo.setPendingInbound(inboundOrderMapper.selectCount(
                new LambdaQueryWrapper<WmsInboundOrder>().eq(WmsInboundOrder::getStatus, 0)));
        vo.setPendingOutbound(outboundOrderMapper.selectCount(
                new LambdaQueryWrapper<WmsOutboundOrder>().eq(WmsOutboundOrder::getStatus, 0)));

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
        return vo;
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
