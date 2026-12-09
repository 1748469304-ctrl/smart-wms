package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.entity.SysPrintLog;
import com.smartwms.wms.entity.WmsDock;
import com.smartwms.wms.entity.WmsInboundDetail;
import com.smartwms.wms.entity.WmsInboundOrder;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsOwner;
import com.smartwms.wms.entity.WmsOutboundDetail;
import com.smartwms.wms.entity.WmsOutboundOrder;
import com.smartwms.wms.entity.WmsPackage;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.mapper.SysPrintLogMapper;
import com.smartwms.wms.mapper.WmsDockMapper;
import com.smartwms.wms.mapper.WmsInboundDetailMapper;
import com.smartwms.wms.mapper.WmsInboundOrderMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsOutboundDetailMapper;
import com.smartwms.wms.mapper.WmsOutboundOrderMapper;
import com.smartwms.wms.mapper.WmsOwnerMapper;
import com.smartwms.wms.mapper.WmsPackageMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.util.WmsUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 打印数据服务：返回单据/标签的打印数据并记录打印日志，前端 PrintView 负责排版与浏览器打印。
 */
@Service
@RequiredArgsConstructor
public class PrintService {

    private final WmsInboundOrderMapper inboundMapper;
    private final WmsInboundDetailMapper inboundDetailMapper;
    private final WmsOutboundOrderMapper outboundMapper;
    private final WmsOutboundDetailMapper outboundDetailMapper;
    private final WmsPackageMapper packageMapper;
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final WmsOwnerMapper ownerMapper;
    private final WmsDockMapper dockMapper;
    private final SysPrintLogMapper printLogMapper;
    private final WaveService waveService;
    private final WmsUtil wmsUtil;

    /** 入库单 */
    public Map<String, Object> inbound(Long id) {
        WmsInboundOrder order = inboundMapper.selectById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        List<WmsInboundDetail> details = inboundDetailMapper.selectList(
                new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getOrderId, id));
        Map<Long, WmsSku> skuMap = skuMap(details.stream().map(WmsInboundDetail::getSkuId).toList());
        Map<Long, WmsLocation> locMap = locMap(details.stream().map(WmsInboundDetail::getLocationId).toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "INBOUND");
        result.put("title", "入库单");
        result.put("orderNo", order.getOrderNo());
        result.put("supplier", order.getSupplier());
        result.put("ownerName", ownerName(order.getOwnerId()));
        result.put("dockName", dockName(order.getDockId()));
        result.put("status", inboundStatusText(order.getStatus()));
        result.put("totalQty", order.getTotalQty());
        result.put("receivedQty", order.getReceivedQty());
        result.put("bizTime", order.getBizTime());
        result.put("createTime", order.getCreateTime());
        result.put("printTime", java.time.LocalDateTime.now());
        result.put("printBy", wmsUtil.operator());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (WmsInboundDetail d : details) {
            Map<String, Object> line = new LinkedHashMap<>();
            line.put("skuCode", name(skuMap, d.getSkuId(), WmsSku::getSkuCode));
            line.put("skuName", name(skuMap, d.getSkuId(), WmsSku::getSkuName));
            line.put("spec", name(skuMap, d.getSkuId(), WmsSku::getSpec));
            line.put("unit", name(skuMap, d.getSkuId(), WmsSku::getUnit));
            line.put("locationCode", name(locMap, d.getLocationId(), WmsLocation::getLocationCode));
            line.put("planQty", d.getPlanQty());
            line.put("putQty", d.getPutQty());
            lines.add(line);
        }
        result.put("lines", lines);
        log("INBOUND", order.getOrderNo());
        return result;
    }

    /** 出库单（含包裹信息） */
    public Map<String, Object> outbound(Long id) {
        WmsOutboundOrder order = outboundMapper.selectById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        List<WmsOutboundDetail> details = outboundDetailMapper.selectList(
                new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        Map<Long, WmsSku> skuMap = skuMap(details.stream().map(WmsOutboundDetail::getSkuId).toList());
        Map<Long, WmsLocation> locMap = locMap(details.stream().map(WmsOutboundDetail::getLocationId).toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "OUTBOUND");
        result.put("title", "出库单");
        result.put("orderNo", order.getOrderNo());
        result.put("customer", order.getCustomer());
        result.put("ownerName", ownerName(order.getOwnerId()));
        result.put("dockName", dockName(order.getDockId()));
        result.put("carrier", order.getCarrier());
        result.put("status", outboundStatusText(order.getStatus()));
        result.put("totalQty", order.getTotalQty());
        result.put("bizTime", order.getBizTime());
        result.put("createTime", order.getCreateTime());
        result.put("printTime", java.time.LocalDateTime.now());
        result.put("printBy", wmsUtil.operator());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (WmsOutboundDetail d : details) {
            Map<String, Object> line = new LinkedHashMap<>();
            line.put("skuCode", name(skuMap, d.getSkuId(), WmsSku::getSkuCode));
            line.put("skuName", name(skuMap, d.getSkuId(), WmsSku::getSkuName));
            line.put("unit", name(skuMap, d.getSkuId(), WmsSku::getUnit));
            line.put("locationCode", name(locMap, d.getLocationId(), WmsLocation::getLocationCode));
            line.put("planQty", d.getPlanQty());
            line.put("pickedQty", d.getPickedQty());
            lines.add(line);
        }
        result.put("lines", lines);
        result.put("packages", packageMapper.selectList(
                        new LambdaQueryWrapper<WmsPackage>().eq(WmsPackage::getOutboundId, id))
                .stream().map(p -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("packageNo", p.getPackageNo());
                    m.put("weightKg", p.getWeightKg());
                    m.put("carrier", p.getCarrier());
                    m.put("trackingNo", p.getTrackingNo());
                    return m;
                }).toList());
        log("OUTBOUND", order.getOrderNo());
        return result;
    }

    /** 拣货单（按波次，任务已按拣货顺序排列） */
    public Map<String, Object> wave(Long id) {
        Map<String, Object> detail = waveService.getDetail(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "WAVE");
        result.put("title", "拣货单");
        result.putAll(detail);
        result.put("printTime", java.time.LocalDateTime.now());
        result.put("printBy", wmsUtil.operator());
        log("WAVE", String.valueOf(detail.get("waveNo")));
        return result;
    }

    /** 商品标签 */
    public Map<String, Object> skuLabels(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请选择要打印标签的商品");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "SKU_LABEL");
        result.put("title", "商品标签");
        result.put("items", skuMapper.selectBatchIds(ids));
        result.put("printTime", java.time.LocalDateTime.now());
        result.put("printBy", wmsUtil.operator());
        log("SKU_LABEL", ids.size() + " 个商品");
        return result;
    }

    /** 库位标签 */
    public Map<String, Object> locationLabels(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请选择要打印标签的库位");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "LOCATION_LABEL");
        result.put("title", "库位标签");
        result.put("items", locationMapper.selectBatchIds(ids));
        result.put("printTime", java.time.LocalDateTime.now());
        result.put("printBy", wmsUtil.operator());
        log("LOCATION_LABEL", ids.size() + " 个库位");
        return result;
    }

    private void log(String bizType, String bizNo) {
        SysPrintLog log = new SysPrintLog();
        log.setBizType(bizType);
        log.setBizNo(bizNo);
        log.setTemplate("default");
        log.setOperator(wmsUtil.operator());
        printLogMapper.insert(log);
    }

    private String inboundStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待收货";
            case 3 -> "已收货待上架";
            case 1 -> "已上架";
            case 2 -> "已取消";
            default -> "未知";
        };
    }

    private String outboundStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待拣货";
            case 3 -> "拣货中";
            case 4 -> "待打包";
            case 5 -> "待发货";
            case 1 -> "已发货";
            case 2 -> "已取消";
            default -> "未知";
        };
    }

    private String ownerName(Long ownerId) {
        WmsOwner owner = ownerId == null ? null : ownerMapper.selectById(ownerId);
        return owner == null ? null : owner.getOwnerName();
    }

    private String dockName(Long dockId) {
        WmsDock dock = dockId == null ? null : dockMapper.selectById(dockId);
        return dock == null ? null : dock.getDockName();
    }

    private Map<Long, WmsSku> skuMap(List<Long> ids) {
        return ids.isEmpty() ? Map.of() : skuMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(WmsSku::getId, s -> s, (a, b) -> a));
    }

    private Map<Long, WmsLocation> locMap(List<Long> ids) {
        return ids.isEmpty() ? Map.of() : locationMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(WmsLocation::getId, l -> l, (a, b) -> a));
    }

    private <T> String name(Map<Long, T> map, Long id, java.util.function.Function<T, String> getter) {
        T value = map.get(id);
        return value == null ? null : getter.apply(value);
    }
}
