package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.mapper.ReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 智能报表：库存报表、出入库明细、出入库统计 */
@Service
@RequiredArgsConstructor
public class ReportService {

    /** 导出单次最大行数，防止一次性拉取全表 */
    private static final int EXPORT_MAX_ROWS = 10000;

    private final ReportMapper reportMapper;

    public List<Map<String, Object>> stock(String dimension) {
        return switch (dimension == null ? "category" : dimension) {
            case "owner" -> reportMapper.stockByOwner();
            case "zone" -> reportMapper.stockByZone();
            case "category" -> reportMapper.stockByCategory();
            default -> throw new BizException("不支持的库存报表维度：" + dimension);
        };
    }

    public IPage<Map<String, Object>> movement(PageQuery page, String bizType, String keyword, String orderNo,
                                               String startDate, String endDate) {
        LocalDateTime[] range = resolveRange(startDate, endDate, 30);
        return reportMapper.pageMovement(new Page<>(page.getPageNum(), page.getPageSize()),
                range[0], range[1], nvl(bizType), nvl(keyword), nvl(orderNo));
    }

    /** 导出出入库明细：复用分页查询，单次最多 EXPORT_MAX_ROWS 行 */
    public List<Map<String, Object>> movementExport(String bizType, String keyword, String orderNo,
                                                    String startDate, String endDate) {
        LocalDateTime[] range = resolveRange(startDate, endDate, 30);
        return reportMapper.pageMovement(new Page<>(1, EXPORT_MAX_ROWS),
                range[0], range[1], nvl(bizType), nvl(keyword), nvl(orderNo)).getRecords();
    }

    /** 出入库统计：趋势 + 出库 TOP10 + 货主对比 */
    public Map<String, Object> ioStat(Integer days, String grain) {
        int d = days == null || days < 1 || days > 365 ? 30 : days;
        String fmt = "month".equals(grain) ? "%Y-%m" : "%Y-%m-%d";
        LocalDateTime start = LocalDate.now().minusDays(d - 1).atStartOfDay();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("trend", reportMapper.ioTrend(start, fmt));
        result.put("topSkus", reportMapper.topOutboundSkus(start));
        result.put("owners", reportMapper.ownerStat(start));
        result.put("days", d);
        result.put("grain", "month".equals(grain) ? "month" : "day");
        return result;
    }

    /** 解析查询区间：仅传开始日则到今天，仅传结束日则前 30 天；结束日取当日 23:59:59 之后（开区间） */
    private LocalDateTime[] resolveRange(String startDate, String endDate, int defaultDays) {
        LocalDateTime start;
        LocalDateTime end;
        try {
            LocalDate today = LocalDate.now();
            LocalDate startDay = startDate == null || startDate.isBlank() ? today.minusDays(defaultDays - 1) : LocalDate.parse(startDate);
            LocalDate endDay = endDate == null || endDate.isBlank() ? today : LocalDate.parse(endDate);
            if (endDay.isBefore(startDay)) {
                throw new BizException("结束日期不能早于开始日期");
            }
            start = startDay.atStartOfDay();
            end = endDay.plusDays(1).atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new BizException("日期格式应为 yyyy-MM-dd");
        }
        return new LocalDateTime[]{start, end};
    }

    private String nvl(String value) {
        return value == null ? "" : value.trim();
    }
}
