package com.smartwms.wms.controller;

import com.smartwms.wms.common.result.R;
import com.smartwms.wms.service.AiAssistService;
import com.smartwms.wms.service.AiVisionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * AI 辅助接口：页面上的「AI 推荐库位 / 拣货路线 / ABC 分析 / 周转率 / 低库存 / 识图」按钮直接调用，
 * 走确定性规则或视觉模型，不经过对话模型，响应快且结果稳定。
 */
@Tag(name = "AI 辅助分析")
@RestController
@RequestMapping("/ai/assist")
@RequiredArgsConstructor
public class AiAssistController {

    private final AiAssistService aiAssistService;
    private final AiVisionService aiVisionService;

    @Operation(summary = "AI 推荐上架库位")
    @GetMapping("/recommend-location")
    public R<Map<String, Object>> recommendLocation(@RequestParam Long skuId,
                                                    @RequestParam(required = false) Integer qty) {
        return R.ok(aiAssistService.recommendLocation(skuId, qty));
    }

    @Operation(summary = "AI 拣货路线规划")
    @GetMapping("/pick-route/{waveId}")
    public R<Map<String, Object>> pickRoute(@PathVariable Long waveId) {
        return R.ok(aiAssistService.planPickRoute(waveId));
    }

    @Operation(summary = "ABC 分类分析")
    @GetMapping("/abc")
    public R<Map<String, Object>> abc(@RequestParam(required = false) Integer days) {
        return R.ok(aiAssistService.abcAnalysis(days));
    }

    @Operation(summary = "库存周转率与滞销分析")
    @GetMapping("/turnover")
    public R<Map<String, Object>> turnover(@RequestParam(required = false) Integer days) {
        return R.ok(aiAssistService.turnover(days));
    }

    @Operation(summary = "低库存清单")
    @GetMapping("/low-stock")
    public R<List<Map<String, Object>>> lowStock() {
        return R.ok(aiAssistService.lowStock());
    }

    @Operation(summary = "识别入库单图片，生成入库单草稿")
    @PostMapping("/vision/inbound-note")
    public R<Map<String, Object>> parseInboundNote(@RequestParam("file") MultipartFile file) {
        return R.ok(aiVisionService.parseInboundNote(file));
    }
}
