package com.smartwms.wms.controller;

import com.smartwms.wms.common.result.R;
import com.smartwms.wms.service.PrintService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "打印")
@RestController
@RequestMapping("/print")
@RequiredArgsConstructor
public class PrintController {

    private final PrintService printService;

    @Operation(summary = "入库单打印数据")
    @GetMapping("/inbound/{id}")
    public R<Map<String, Object>> inbound(@PathVariable Long id) {
        return R.ok(printService.inbound(id));
    }

    @Operation(summary = "出库单打印数据")
    @GetMapping("/outbound/{id}")
    public R<Map<String, Object>> outbound(@PathVariable Long id) {
        return R.ok(printService.outbound(id));
    }

    @Operation(summary = "拣货单打印数据（按波次）")
    @GetMapping("/wave/{id}")
    public R<Map<String, Object>> wave(@PathVariable Long id) {
        return R.ok(printService.wave(id));
    }

    @Operation(summary = "商品标签打印数据")
    @GetMapping("/sku-label")
    public R<Map<String, Object>> skuLabels(@RequestParam List<Long> ids) {
        return R.ok(printService.skuLabels(ids));
    }

    @Operation(summary = "库位标签打印数据")
    @GetMapping("/location-label")
    public R<Map<String, Object>> locationLabels(@RequestParam List<Long> ids) {
        return R.ok(printService.locationLabels(ids));
    }
}
