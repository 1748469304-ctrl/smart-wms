package com.smartwms.wms.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import com.smartwms.wms.integration.OutboundShippedEvent;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.common.WmsStatus;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.config.SseEventPublisher;
import com.smartwms.wms.dto.OutboundOrderDTO;
import com.smartwms.wms.dto.OutboundQueryDTO;
import com.smartwms.wms.dto.PackageDTO;
import com.smartwms.wms.entity.WmsDock;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsOwner;
import com.smartwms.wms.entity.WmsPackage;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsOutboundDetail;
import com.smartwms.wms.entity.WmsOutboundOrder;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.entity.SysUser;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.mapper.SysUserMapper;
import com.smartwms.wms.mapper.WmsDockMapper;
import com.smartwms.wms.mapper.WmsOwnerMapper;
import com.smartwms.wms.mapper.WmsPackageMapper;
import com.smartwms.wms.mapper.WmsWaveMapper;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsOutboundDetailMapper;
import com.smartwms.wms.mapper.WmsOutboundOrderMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import com.smartwms.wms.entity.WmsWave;
import com.smartwms.wms.service.OutboundOrderService;
import com.smartwms.wms.util.WmsUtil;
import com.smartwms.wms.vo.OutboundDetailVO;
import com.smartwms.wms.vo.OutboundOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OutboundOrderServiceImpl extends ServiceImpl<WmsOutboundOrderMapper, WmsOutboundOrder>
        implements OutboundOrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WmsOutboundDetailMapper detailMapper;
    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final SseEventPublisher ssePublisher;
    private final ApplicationEventPublisher eventPublisher;
    private final SysUserMapper sysUserMapper;
    private final WmsOwnerMapper ownerMapper;
    private final WmsDockMapper dockMapper;
    private final WmsPackageMapper packageMapper;
    private final WmsWaveMapper waveMapper;
    private final WmsUtil wmsUtil;

    @Override
    public IPage<WmsOutboundOrder> pageQuery(OutboundQueryDTO q) {
        LambdaQueryWrapper<WmsOutboundOrder> wrapper = new LambdaQueryWrapper<WmsOutboundOrder>()
                .like(StringUtils.hasText(q.getOrderNo()), WmsOutboundOrder::getOrderNo, q.getOrderNo())
                .eq(q.getStatus() != null, WmsOutboundOrder::getStatus, q.getStatus())
                .orderByDesc(WmsOutboundOrder::getId);
        IPage<WmsOutboundOrder> result = page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
        fillPickedQty(result.getRecords());
        return result;
    }

    @Override
    public OutboundOrderVO getDetail(Long id) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        List<WmsOutboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        if (details.isEmpty()) {
            throw new BizException("出库单明细缺失");
        }

        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(
                        details.stream().map(WmsOutboundDetail::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsSku::getId, s -> s));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(
                        details.stream().map(WmsOutboundDetail::getLocationId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsLocation::getId, l -> l));

        List<OutboundDetailVO> detailVOS = details.stream().map(d -> {
            OutboundDetailVO vo = new OutboundDetailVO();
            vo.setDetailId(d.getId());
            vo.setSkuId(d.getSkuId());
            vo.setLocationId(d.getLocationId());
            vo.setPlanQty(d.getPlanQty());
            vo.setActualQty(d.getActualQty());
            vo.setPickedQty(d.getPickedQty());
            vo.setPackedQty(d.getPackedQty());
            WmsSku sku = skuMap.get(d.getSkuId());
            if (sku != null) {
                vo.setSkuCode(sku.getSkuCode());
                vo.setSkuName(sku.getSkuName());
                vo.setUnit(sku.getUnit());
            }
            WmsLocation loc = locMap.get(d.getLocationId());
            if (loc != null) {
                vo.setLocationCode(loc.getLocationCode());
            }
            return vo;
        }).toList();

        OutboundOrderVO vo = new OutboundOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setWarehouseId(order.getWarehouseId());
        vo.setCustomer(order.getCustomer());
        vo.setBizTime(order.getBizTime());
        vo.setStatus(order.getStatus());
        vo.setTotalQty(order.getTotalQty());
        vo.setRemark(order.getRemark());
        vo.setCreateTime(order.getCreateTime());
        vo.setOwnerId(order.getOwnerId());
        WmsOwner owner = order.getOwnerId() == null ? null : ownerMapper.selectById(order.getOwnerId());
        vo.setOwnerName(owner == null ? null : owner.getOwnerName());
        vo.setDockId(order.getDockId());
        WmsDock dock = order.getDockId() == null ? null : dockMapper.selectById(order.getDockId());
        vo.setDockName(dock == null ? null : dock.getDockName());
        vo.setCarrier(order.getCarrier());
        vo.setWaveId(order.getWaveId());
        WmsWave wave = order.getWaveId() == null ? null : waveMapper.selectById(order.getWaveId());
        vo.setWaveNo(wave == null ? null : wave.getWaveNo());
        // 汇总数量以明细为准：快速发货回写、波次拣货回写都落在明细上
        vo.setPickedQty(details.stream().mapToInt(d -> nvl(d.getPickedQty())).sum());
        vo.setPackages(packageMapper.selectList(
                new LambdaQueryWrapper<WmsPackage>().eq(WmsPackage::getOutboundId, id)));
        vo.setDetails(detailVOS);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createOrder(OutboundOrderDTO dto) {
        // 1. 校验、合并同 商品+库位 明细
        Map<String, OutboundOrderDTO.Line> merged = new LinkedHashMap<>();
        for (OutboundOrderDTO.Line line : dto.getLines()) {
            if (line.getSkuId() == null || line.getLocationId() == null || line.getPlanQty() == null
                    || line.getPlanQty() <= 0) {
                throw new BizException("明细行商品、库位、数量必须完整且数量大于 0");
            }
            WmsSku sku = skuMapper.selectById(line.getSkuId());
            if (sku == null || sku.getStatus() == null || sku.getStatus() != 1) {
                throw new BizException("商品不存在或已停用，id=" + line.getSkuId());
            }
            WmsLocation location = locationMapper.selectById(line.getLocationId());
            if (location == null || location.getStatus() == null || location.getStatus() != 1) {
                throw new BizException("库位不存在或已停用，id=" + line.getLocationId());
            }
            String key = line.getSkuId() + "_" + line.getLocationId();
            merged.merge(key, line, (a, b) -> {
                a.setPlanQty(a.getPlanQty() + b.getPlanQty());
                return a;
            });
        }
        if (merged.isEmpty()) {
            throw new BizException("出库明细不能为空");
        }

        // 2. 建单前预检库存（友好提示；发货时仍有数据库条件扣减兜底防超卖）
        for (OutboundOrderDTO.Line line : merged.values()) {
            WmsInventory inventory = inventoryMapper.selectOne(
                    new LambdaQueryWrapper<WmsInventory>()
                            .eq(WmsInventory::getSkuId, line.getSkuId())
                            .eq(WmsInventory::getLocationId, line.getLocationId()));
            int available = inventory == null || inventory.getQuantity() == null ? 0 : inventory.getQuantity();
            if (available < line.getPlanQty()) {
                WmsSku sku = skuMapper.selectById(line.getSkuId());
                WmsLocation loc = locationMapper.selectById(line.getLocationId());
                throw new BizException(String.format(
                        "库存不足：%s 在库位 %s 可用 %d，申请出库 %d",
                        sku == null ? line.getSkuId() : sku.getSkuName(),
                        loc == null ? line.getLocationId() : loc.getLocationCode(),
                        available, line.getPlanQty()));
            }
        }

        // 3. 落主表与明细
        WmsOutboundOrder order = new WmsOutboundOrder();
        order.setOrderNo(generateOrderNo());
        order.setWarehouseId(dto.getWarehouseId() == null ? 1L : dto.getWarehouseId());
        order.setCustomer(dto.getCustomer());
        order.setOwnerId(dto.getOwnerId());
        order.setDockId(dto.getDockId());
        order.setCarrier(dto.getCarrier());
        order.setStatus(WmsStatus.OUTBOUND_PENDING_PICK);
        order.setTotalQty(merged.values().stream().mapToInt(OutboundOrderDTO.Line::getPlanQty).sum());
        order.setRemark(dto.getRemark());
        save(order);

        List<WmsOutboundDetail> details = new ArrayList<>();
        for (OutboundOrderDTO.Line line : merged.values()) {
            WmsOutboundDetail d = new WmsOutboundDetail();
            d.setOrderId(order.getId());
            d.setSkuId(line.getSkuId());
            d.setLocationId(line.getLocationId());
            d.setPlanQty(line.getPlanQty());
            d.setActualQty(0);
            d.setPickedQty(0);
            d.setPackedQty(0);
            details.add(d);
        }
        details.forEach(detailMapper::insert);
        return order.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ship(Long id) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        boolean quickShip = order.getStatus() == WmsStatus.OUTBOUND_PENDING_PICK;
        boolean shipPacked = order.getStatus() == WmsStatus.OUTBOUND_PENDING_SHIP;
        if (!quickShip && !shipPacked) {
            throw new BizException("只有待拣货（快速发货）或待发货（已打包）的出库单才能发货");
        }
        List<WmsOutboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        if (details.isEmpty()) {
            throw new BizException("出库单没有明细，无法发货");
        }

        String operator = currentOperator();
        LocalDateTime now = LocalDateTime.now();

        if (quickShip) {
            // 未走波次：按计划数量一次性「拣货 + 打包 + 发货」，扣减并写流水
            for (WmsOutboundDetail d : details) {
                int qty = d.getPlanQty();
            // 数据库条件扣减：影响行数 0 即库存不足，抛异常整单回滚，从根本上防止超卖
            int affected = inventoryMapper.deductWithCheck(
                    d.getSkuId(), d.getLocationId(), qty, operator);
            if (affected == 0) {
                WmsSku sku = skuMapper.selectById(d.getSkuId());
                WmsLocation loc = locationMapper.selectById(d.getLocationId());
                throw new BizException(String.format(
                        "库存不足，整单回滚：%s 在库位 %s 可用数量小于 %d",
                        sku == null ? String.valueOf(d.getSkuId()) : sku.getSkuName(),
                        loc == null ? String.valueOf(d.getLocationId()) : loc.getLocationCode(),
                        qty));
            }

            d.setActualQty(qty);
            detailMapper.updateById(d);

            WmsInventory inventory = inventoryMapper.selectOne(
                    new LambdaQueryWrapper<WmsInventory>()
                            .eq(WmsInventory::getSkuId, d.getSkuId())
                            .eq(WmsInventory::getLocationId, d.getLocationId()));
            WmsStockRecord record = new WmsStockRecord();
            record.setBizType("OUT");
            record.setOrderNo(order.getOrderNo());
            record.setSkuId(d.getSkuId());
            record.setLocationId(d.getLocationId());
            record.setChangeQty(-qty);
                record.setBalanceQty(inventory.getQuantity());
                record.setOperator(operator);
                record.setCreateTime(now);
                stockRecordMapper.insert(record);

                d.setActualQty(qty);
                d.setPickedQty(qty);
                d.setPackedQty(qty);
                detailMapper.updateById(d);
            }
        } else {
            // 已打包：库存已在拣货确认时扣减，这里只做发货确认，并把包裹置为已发货
            packageMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WmsPackage>()
                    .eq(WmsPackage::getOutboundId, id)
                    .set(WmsPackage::getStatus, 1));
            if (StringUtils.hasText(order.getCarrier())) {
                packageMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<WmsPackage>()
                        .eq(WmsPackage::getOutboundId, id)
                        .set(WmsPackage::getCarrier, order.getCarrier()));
            }
        }

        order.setStatus(WmsStatus.OUTBOUND_SHIPPED);
        order.setBizTime(now);
        updateById(order);

        // 通知工作台实时刷新
        ssePublisher.publish("stock-change",
                "{\"type\":\"outbound\",\"orderNo\":\"" + order.getOrderNo() + "\"}");
        // 事务提交后由物流适配器补运单号并回调 OMS
        eventPublisher.publishEvent(new OutboundShippedEvent(this, id, order.getOrderNo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        if (order.getStatus() != WmsStatus.OUTBOUND_PENDING_PICK) {
            throw new BizException("只有待拣货的出库单才能取消；已进入波次的请取消对应波次");
        }
        order.setStatus(WmsStatus.OUTBOUND_CANCELLED);
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        if (order.getStatus() != WmsStatus.OUTBOUND_PENDING_PICK) {
            throw new BizException("只能删除待拣货的出库单");
        }
        detailMapper.delete(new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pack(Long id, PackageDTO dto) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        if (order.getStatus() != WmsStatus.OUTBOUND_PENDING_PACK) {
            throw new BizException("只有待打包的出库单才能打包；请先完成波次拣货");
        }
        List<WmsOutboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        if (details.isEmpty()) {
            throw new BizException("出库单没有明细，无法打包");
        }

        String operator = currentOperator();
        WmsPackage pkg = new WmsPackage();
        pkg.setOutboundId(id);
        pkg.setPackageNo(wmsUtil.genNo("PK"));
        pkg.setLengthCm(dto.getLengthCm());
        pkg.setWidthCm(dto.getWidthCm());
        pkg.setHeightCm(dto.getHeightCm());
        pkg.setWeightKg(dto.getWeightKg());
        pkg.setCarrier(dto.getCarrier());
        pkg.setTrackingNo(dto.getTrackingNo());
        pkg.setStatus(0);
        pkg.setCreateBy(operator);
        packageMapper.insert(pkg);

        // 打包数量 = 实拣数量；缺货行实拣为 0，打包数量也为 0
        for (WmsOutboundDetail d : details) {
            d.setPackedQty(nvl(d.getPickedQty()));
            d.setActualQty(nvl(d.getPickedQty()));
            detailMapper.updateById(d);
        }

        order.setStatus(WmsStatus.OUTBOUND_PENDING_SHIP);
        if (StringUtils.hasText(dto.getCarrier())) {
            order.setCarrier(dto.getCarrier());
        }
        updateById(order);
        ssePublisher.publish("stock-change",
                "{\"type\":\"pack\",\"orderNo\":\"" + order.getOrderNo() + "\"}");
    }

    /** 列表的「已拣数量」取明细汇总，一次分组查询补齐，避免逐行查库 */
    private void fillPickedQty(List<WmsOutboundOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        List<Long> ids = orders.stream().map(WmsOutboundOrder::getId).toList();
        Map<Long, Integer> sums = new java.util.HashMap<>();
        for (Map<String, Object> row : detailMapper.selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<WmsOutboundDetail>()
                        .select("order_id AS order_id", "COALESCE(SUM(picked_qty), 0) AS picked_qty")
                        .in("order_id", ids)
                        .groupBy("order_id"))) {
            // 结果键名随 map-underscore-to-camel-case 配置而异，两种写法都兼容
            Object orderId = row.getOrDefault("order_id", row.get("orderId"));
            Object qty = row.getOrDefault("picked_qty", row.get("pickedQty"));
            if (orderId instanceof Number orderIdNum) {
                sums.put(orderIdNum.longValue(), qty instanceof Number n ? n.intValue() : 0);
            }
        }
        orders.forEach(o -> o.setPickedQty(sums.getOrDefault(o.getId(), 0)));
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private String generateOrderNo() {
        return "OUT" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String currentOperator() {
        try {
            Long uid = StpUtil.getLoginIdAsLong();
            SysUser u = sysUserMapper.selectById(uid);
            return u != null ? u.getUsername() : String.valueOf(uid);
        } catch (Exception e) {
            return "system";
        }
    }
}
