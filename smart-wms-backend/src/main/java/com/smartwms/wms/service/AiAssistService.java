package com.smartwms.wms.service;

import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.mapper.AiAssistMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 辅助分析的确定性规则层：推荐库位、拣货路线、ABC、周转率、低库存。
 * 大模型工具与 REST 接口都调用这里，保证「模型说的数字」与「页面显示的数字」同源。
 */
@Service
@RequiredArgsConstructor
public class AiAssistService {

    private final AiAssistMapper aiAssistMapper;
    private final ReportService reportService;

    /**
     * 推荐上架库位（规则打分，满分 100）：
     * 已存放同款商品 +40；与同分类商品同库区 +20；靠前拣货位（A 类商品权重更高）最多 +20；库位越空 +10~0。
     * 硬约束：不允许混放的库位若已存其他商品则排除；剩余容量不足则排除。
     */
    public Map<String, Object> recommendLocation(Long skuId, Integer qty) {
        Map<String, Object> sku = c(aiAssistMapper.selectSku(skuId));
        if (sku == null) {
            throw new BizException("商品不存在");
        }
        int need = qty == null || qty <= 0 ? 1 : qty;
        Map<String, Object> zoneRow = sku.get("category") == null ? null
                : c(aiAssistMapper.mainZoneOfCategory(String.valueOf(sku.get("category"))));
        String mainZone = zoneRow == null ? null : String.valueOf(zoneRow.get("zone"));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : aiAssistMapper.listCandidateLocations(skuId)) {
            row = c(row);
            int sameSkuQty = num(row.get("sameSkuQty"));
            int skuCnt = num(row.get("skuCnt"));
            int used = num(row.get("usedQty"));
            Integer capacity = (Integer) row.get("capacity") == null ? null : num(row.get("capacity"));
            int allowMix = num(row.get("allowMix"));
            if (allowMix == 0 && skuCnt > 0 && sameSkuQty == 0) {
                continue;
            }
            if (capacity != null && capacity - used < need) {
                continue;
            }

            List<String> reasons = new ArrayList<>();
            int score = 0;
            if (sameSkuQty > 0) {
                score += 40;
                reasons.add("该库位已存放同款商品 " + sameSkuQty + " 件，集中存放便于拣货");
            }
            if (mainZone != null && mainZone.equals(row.get("zone"))) {
                score += 20;
                reasons.add("与同类商品所在库区一致（" + mainZone + "）");
            }
            int pickSeq = num(row.get("pickSeq"));
            int pickWeight = "A".equalsIgnoreCase(String.valueOf(sku.get("abcClass"))) ? 20 : 10;
            int pickBonus = pickSeq <= 0 ? 0 : Math.max(0, pickWeight - pickSeq);
            score += pickBonus;
            if (pickBonus >= pickWeight - 2) {
                reasons.add("靠近拣货动线前端（拣货顺序 " + pickSeq + "）");
            }
            if (capacity != null && capacity > 0) {
                int free = Math.max(0, 10 - (used * 10 / capacity));
                score += free;
                reasons.add("剩余容量 " + (capacity - used) + "，使用率 " + (used * 100 / capacity) + "%");
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("locationId", row.get("id"));
            item.put("locationCode", row.get("locationCode"));
            item.put("zone", row.get("zone"));
            item.put("score", score);
            item.put("reasons", reasons);
            result.add(item);
        }
        result.sort((a, b) -> num(b.get("score")) - num(a.get("score")));
        if (result.size() > 3) {
            result = result.subList(0, 3);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("skuId", skuId);
        out.put("skuCode", sku.get("skuCode"));
        out.put("skuName", sku.get("skuName"));
        out.put("qty", need);
        out.put("recommendations", result);
        out.put("bestLocationCode", result.isEmpty() ? null : result.get(0).get("locationCode"));
        out.put("summary", result.isEmpty()
                ? "没有满足条件的库位：请检查库位容量或混放限制"
                : "建议上架到 " + result.get(0).get("locationCode") + "，共 " + result.size() + " 个候选库位");
        return out;
    }

    /** 拣货路线：按库位拣货顺序排列，并估算步行距离（相邻库位拣货序号每差 1 记 10 米） */
    public Map<String, Object> planPickRoute(Long waveId) {
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (Map<String, Object> t : aiAssistMapper.listWaveTasks(waveId)) {
            tasks.add(c(t));
        }
        if (tasks.isEmpty()) {
            throw new BizException("该波次没有待拣任务，请确认波次已创建且未完成");
        }
        int distance = 0;
        int pendingQty = 0;
        List<Map<String, Object>> steps = new ArrayList<>();
        int prevSeq = 0;
        for (int i = 0; i < tasks.size(); i++) {
            Map<String, Object> t = tasks.get(i);
            int seq = num(t.get("pickSeq"));
            if (i > 0) {
                distance += Math.abs(seq - prevSeq) * 10;
            }
            prevSeq = seq;
            int remain = num(t.get("pickQty")) - num(t.get("pickedQty"));
            pendingQty += remain;
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("order", i + 1);
            step.put("taskId", t.get("taskId"));
            step.put("locationCode", t.get("locationCode"));
            step.put("skuCode", t.get("skuCode"));
            step.put("skuName", t.get("skuName"));
            step.put("qty", remain);
            steps.add(step);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("waveId", waveId);
        out.put("steps", steps);
        out.put("stepCount", steps.size());
        out.put("estimatedMeters", distance);
        out.put("pendingQty", pendingQty);
        out.put("summary", "共 " + steps.size() + " 个拣货步骤，依次前往 "
                + String.join(" → ", steps.stream().map(s -> String.valueOf(s.get("locationCode"))).distinct().toList()));
        return out;
    }

    /** ABC 分类：按期间出库量降序，累计占比 ≤70% 为 A、≤90% 为 B，其余为 C */
    public Map<String, Object> abcAnalysis(Integer days) {
        int d = range(days);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> r : aiAssistMapper.skuMovement(LocalDate.now().minusDays(d).atStartOfDay())) {
            rows.add(c(r));
        }
        rows.removeIf(r -> num(r.get("outQty")) <= 0);
        long total = rows.stream().mapToLong(r -> num(r.get("outQty"))).sum();
        long cum = 0;
        int a = 0;
        int b = 0;
        for (Map<String, Object> r : rows) {
            cum += num(r.get("outQty"));
            String cls = total == 0 ? "C" : (cum * 100L <= total * 70L ? "A" : (cum * 100L <= total * 90L ? "B" : "C"));
            if ("A".equals(cls)) {
                a++;
            } else if ("B".equals(cls)) {
                b++;
            }
            r.put("abcClass", cls);
            r.put("ratio", total == 0 ? 0 : pct(num(r.get("outQty")), total));
            r.remove("netQty");
            r.remove("inQty");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("days", d);
        out.put("totalOutQty", total);
        out.put("classCount", Map.of("A", a, "B", b, "C", rows.size() - a - b));
        out.put("items", rows);
        out.put("summary", "近 " + d + " 天共出库 " + total + " 件：A 类 " + a + " 种、B 类 " + b
                + " 种、C 类 " + (rows.size() - a - b) + " 种，A 类商品建议放在拣货动线前端的库位");
        return out;
    }

    /** 周转率：期间出库量 ÷ 平均库存；平均库存 =（期初 + 期末）/ 2，期初 = 期末 − 期间净变动 */
    public Map<String, Object> turnover(Integer days) {
        int d = range(days);
        Map<Long, Long> totalQty = new LinkedHashMap<>();
        for (Map<String, Object> r : aiAssistMapper.skuTotalQty()) {
            r = c(r);
            totalQty.put(((Number) r.get("skuId")).longValue(), (long) num(r.get("qty")));
        }
        List<Map<String, Object>> items = new ArrayList<>();
        List<Map<String, Object>> stale = new ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (Map<String, Object> r0 : aiAssistMapper.skuMovement(LocalDate.now().minusDays(d).atStartOfDay())) {
            Map<String, Object> r = c(r0);
            long endQty = totalQty.getOrDefault(((Number) r.get("skuId")).longValue(), 0L);
            long outQty = num(r.get("outQty"));
            long beginQty = endQty - num(r.get("netQty"));
            if (beginQty < 0) {
                beginQty = 0;
            }
            BigDecimal avg = BigDecimal.valueOf(beginQty + endQty).divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
            BigDecimal rate = avg.signum() == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(outQty).divide(avg, 2, RoundingMode.HALF_UP);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("skuCode", r.get("skuCode"));
            item.put("skuName", r.get("skuName"));
            item.put("outQty", outQty);
            item.put("endQty", endQty);
            item.put("avgStock", avg);
            item.put("turnoverRate", rate);
            items.add(item);
            sum = sum.add(rate);
            if (outQty == 0 && endQty > 0) {
                stale.add(item);
            }
        }
        items.sort((x, y) -> ((BigDecimal) y.get("turnoverRate")).compareTo((BigDecimal) x.get("turnoverRate")));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("days", d);
        out.put("avgTurnoverRate", items.isEmpty() ? BigDecimal.ZERO
                : sum.divide(BigDecimal.valueOf(items.size()), 2, RoundingMode.HALF_UP));
        out.put("items", items);
        out.put("staleItems", stale);
        out.put("summary", "近 " + d + " 天平均周转率 " + out.get("avgTurnoverRate") + "，有 " + stale.size()
                + " 种商品有库存但零出库，建议促销或调拨");
        return out;
    }

    public List<Map<String, Object>> lowStock() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> r0 : aiAssistMapper.listLowStock()) {
            Map<String, Object> r = c(r0);
            r.put("gap", num(r.get("safetyStock")) - num(r.get("qty")));
        }
        return rows;
    }

    public Map<String, Object> trend(Integer days) {
        return reportService.ioStat(days, "day");
    }

    /** MyBatis 返回的列名可能是下划线形式，这里补一份驼峰键，两种写法都能取到 */
    private Map<String, Object> c(Map<String, Object> row) {
        if (row == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((k, v) -> {
            out.put(k, v);
            if (k.contains("_")) {
                StringBuilder sb = new StringBuilder();
                boolean upper = false;
                for (char ch : k.toCharArray()) {
                    if (ch == '_') {
                        upper = true;
                    } else {
                        sb.append(upper ? Character.toUpperCase(ch) : ch);
                        upper = false;
                    }
                }
                out.put(sb.toString(), v);
            }
        });
        return out;
    }

    private int range(Integer days) {
        return days == null || days < 1 || days > 365 ? 30 : days;
    }

    private int num(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private BigDecimal pct(long part, long total) {
        return BigDecimal.valueOf(part * 100L).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }
}
