package com.smartwms.wms.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartwms.wms.service.AiAssistService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 大模型函数调用工具集（除查库存外的 8 个）：参数校验与取数都在 AiAssistService，
 * 这里只负责把结果转成 JSON 文本交给模型，由模型组织语言回答用户。
 */
@Component
@RequiredArgsConstructor
public class WmsAiTools {

    private final AiAssistService aiAssistService;
    private final ObjectMapper objectMapper;

    @Tool(description = "为某个商品推荐上架库位：入参商品ID和上架数量，返回按规则打分排序的候选库位、每个库位的推荐理由，以及最优库位编码")
    public String recommendLocation(@ToolParam(description = "商品ID，数字") Long skuId,
                                    @ToolParam(description = "上架数量，数字，可省略") Integer qty) {
        return json(aiAssistService.recommendLocation(skuId, qty));
    }

    @Tool(description = "规划某个波次的拣货路线：入参波次ID，返回按库位拣货顺序排列的步骤列表、步数和预计步行距离")
    public String planPickRoute(@ToolParam(description = "波次ID，数字") Long waveId) {
        return json(aiAssistService.planPickRoute(waveId));
    }

    @Tool(description = "查询最近若干天的出入库趋势，返回每日入库量、出库量、出库量前10的商品和各货主的出入库量")
    public String getInboundOutboundTrend(@ToolParam(description = "统计天数，默认30，最大365") Integer days) {
        Map<String, Object> data = aiAssistService.trend(days);
        Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("days", data.get("days"));
        out.put("trend", data.get("trend"));
        out.put("topSkus", data.get("topSkus"));
        out.put("owners", data.get("owners"));
        return json(out);
    }

    @Tool(description = "ABC 分类分析：按最近若干天的出库量把商品分为 A/B/C 三类，返回每类商品数量和明细")
    public String getAbcAnalysis(@ToolParam(description = "统计天数，默认30，最大365") Integer days) {
        return json(aiAssistService.abcAnalysis(days));
    }

    @Tool(description = "库存周转率分析：返回最近若干天各商品的出库量、平均库存、周转率，以及有库存但零出库的滞销商品")
    public String getTurnover(@ToolParam(description = "统计天数，默认30，最大365") Integer days) {
        return json(aiAssistService.turnover(days));
    }

    @Tool(description = "查询低库存商品清单：现存量不高于安全库存的商品，以及需要补货的数量")
    public String getLowStock() {
        List<Map<String, Object>> rows = aiAssistService.lowStock();
        return json(Map.of("count", rows.size(), "items", rows));
    }

    private String json(Object value) {
        try {
            String text = objectMapper.writeValueAsString(value);
            return text.length() > 6000 ? text.substring(0, 6000) + "...(结果过长已截断)" : text;
        } catch (Exception e) {
            return "结果序列化失败：" + e.getMessage();
        }
    }
}
