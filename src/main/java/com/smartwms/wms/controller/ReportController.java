package com.smartwms.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.common.result.R;
import com.smartwms.wms.service.ReportService;
import com.smartwms.wms.util.CsvUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Tag(name = "智能报表")
@RestController
@RequestMapping("/report")
@RequiredArgsConstructor
public class ReportController {

    private static final String[] STOCK_HEADERS = {"分组", "SKU数", "库存数量", "0-30天", "31-90天", "90天以上"};
    private static final String[] STOCK_KEYS = {"name", "sku_count", "total_qty", "qty_0_30", "qty_31_90", "qty_90_plus"};
    private static final String[] MOVE_HEADERS = {"时间", "类型", "单号", "商品编码", "商品名称", "库位", "变动数量", "结存数量", "操作人"};
    private static final String[] MOVE_KEYS = {"create_time", "biz_type", "order_no", "sku_code", "sku_name",
            "location_code", "change_qty", "balance_qty", "operator"};

    private final ReportService reportService;

    @Operation(summary = "库存报表；dimension=category分类 / owner货主 / zone库区")
    @GetMapping("/stock")
    public R<List<Map<String, Object>>> stock(@RequestParam(defaultValue = "category") String dimension) {
        return R.ok(reportService.stock(dimension));
    }

    @Operation(summary = "库存报表导出 CSV")
    @GetMapping("/stock/export")
    public void stockExport(@RequestParam(defaultValue = "category") String dimension,
                            HttpServletResponse response) throws IOException {
        CsvUtil.export(response, "库存报表.csv", STOCK_HEADERS, STOCK_KEYS, reportService.stock(dimension));
    }

    @Operation(summary = "出入库明细分页")
    @GetMapping("/movement")
    public R<IPage<Map<String, Object>>> movement(PageQuery page, @RequestParam(required = false) String bizType,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) String orderNo,
                                                  @RequestParam(required = false) String startDate,
                                                  @RequestParam(required = false) String endDate) {
        return R.ok(reportService.movement(page, bizType, keyword, orderNo, startDate, endDate));
    }

    @Operation(summary = "出入库明细导出 CSV")
    @GetMapping("/movement/export")
    public void movementExport(@RequestParam(required = false) String bizType,
                               @RequestParam(required = false) String keyword,
                               @RequestParam(required = false) String orderNo,
                               @RequestParam(required = false) String startDate,
                               @RequestParam(required = false) String endDate,
                               HttpServletResponse response) throws IOException {
        CsvUtil.export(response, "出入库明细.csv", MOVE_HEADERS, MOVE_KEYS,
                reportService.movementExport(bizType, keyword, orderNo, startDate, endDate));
    }

    @Operation(summary = "出入库统计；days 统计天数，grain=day / month")
    @GetMapping("/io-stat")
    public R<Map<String, Object>> ioStat(@RequestParam(required = false) Integer days,
                                         @RequestParam(defaultValue = "day") String grain) {
        return R.ok(reportService.ioStat(days, grain));
    }
}
