package com.smartwms.wms.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.common.WmsStatus;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.config.SseEventPublisher;
import com.smartwms.wms.dto.InboundOrderDTO;
import com.smartwms.wms.dto.InboundQueryDTO;
import com.smartwms.wms.dto.PutAwayDTO;
import com.smartwms.wms.entity.SysUser;
import com.smartwms.wms.entity.WmsDock;
import com.smartwms.wms.entity.WmsInboundDetail;
import com.smartwms.wms.entity.WmsInboundOrder;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsOwner;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.mapper.SysUserMapper;
import com.smartwms.wms.mapper.WmsDockMapper;
import com.smartwms.wms.mapper.WmsInboundDetailMapper;
import com.smartwms.wms.mapper.WmsInboundOrderMapper;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsOwnerMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import com.smartwms.wms.service.InboundOrderService;
import com.smartwms.wms.service.StockLedger;
import com.smartwms.wms.vo.InboundDetailVO;
import com.smartwms.wms.vo.InboundOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class InboundOrderServiceImpl extends ServiceImpl<WmsInboundOrderMapper, WmsInboundOrder>
        implements InboundOrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WmsInboundDetailMapper detailMapper;
    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final SseEventPublisher ssePublisher;
    private final SysUserMapper sysUserMapper;
    private final WmsOwnerMapper ownerMapper;
    private final WmsDockMapper dockMapper;
    private final StockLedger ledger;

    @Override
    public IPage<WmsInboundOrder> pageQuery(InboundQueryDTO q) {
        LambdaQueryWrapper<WmsInboundOrder> wrapper = new LambdaQueryWrapper<WmsInboundOrder>()
                .like(StringUtils.hasText(q.getOrderNo()), WmsInboundOrder::getOrderNo, q.getOrderNo())
                .eq(q.getStatus() != null, WmsInboundOrder::getStatus, q.getStatus())
                .orderByDesc(WmsInboundOrder::getId);
        return page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
    }

    @Override
    public InboundOrderVO getDetail(Long id) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        List<WmsInboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getOrderId, id));
        if (details.isEmpty()) {
            throw new BizException("入库单明细缺失");
        }

        List<Long> skuIds = details.stream().map(WmsInboundDetail::getSkuId).distinct().toList();
        List<Long> locationIds = details.stream().map(WmsInboundDetail::getLocationId).distinct().toList();
        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(skuIds).stream()
                .collect(Collectors.toMap(WmsSku::getId, s -> s));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(locationIds).stream()
                .collect(Collectors.toMap(WmsLocation::getId, l -> l));

        List<InboundDetailVO> detailVOS = details.stream().map(d -> {
            InboundDetailVO vo = new InboundDetailVO();
            vo.setDetailId(d.getId());
            vo.setSkuId(d.getSkuId());
            vo.setLocationId(d.getLocationId());
            vo.setPlanQty(d.getPlanQty());
            vo.setActualQty(d.getActualQty());
            vo.setReceivedQty(d.getReceivedQty());
            vo.setPutQty(d.getPutQty());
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

        InboundOrderVO vo = new InboundOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setWarehouseId(order.getWarehouseId());
        vo.setSupplier(order.getSupplier());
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
        vo.setReceivedQty(order.getReceivedQty());
        vo.setDetails(detailVOS);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createOrder(InboundOrderDTO dto) {
        // 1. 校验并合并同 商品+库位 的明细行
        Map<String, InboundOrderDTO.Line> merged = new LinkedHashMap<>();
        for (InboundOrderDTO.Line line : dto.getLines()) {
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
            throw new BizException("入库明细不能为空");
        }

        // 2. 落主表
        WmsInboundOrder order = new WmsInboundOrder();
        order.setOrderNo(generateOrderNo());
        order.setWarehouseId(dto.getWarehouseId() == null ? 1L : dto.getWarehouseId());
        order.setSupplier(dto.getSupplier());
        order.setOwnerId(dto.getOwnerId());
        order.setDockId(dto.getDockId());
        order.setStatus(0);
        order.setTotalQty(merged.values().stream().mapToInt(InboundOrderDTO.Line::getPlanQty).sum());
        order.setReceivedQty(0);
        order.setRemark(dto.getRemark());
        save(order);

        // 3. 落明细
        List<WmsInboundDetail> details = new ArrayList<>();
        for (InboundOrderDTO.Line line : merged.values()) {
            WmsInboundDetail d = new WmsInboundDetail();
            d.setOrderId(order.getId());
            d.setSkuId(line.getSkuId());
            d.setLocationId(line.getLocationId());
            d.setPlanQty(line.getPlanQty());
            d.setActualQty(0);
            details.add(d);
        }
        details.forEach(detailMapper::insert);
        return order.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receive(Long id) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("只有待收货的入库单才能收货上架");
        }
        List<WmsInboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getOrderId, id));
        if (details.isEmpty()) {
            throw new BizException("入库单没有明细，无法上架");
        }

        String operator = currentOperator();
        LocalDateTime now = LocalDateTime.now();

        for (WmsInboundDetail d : details) {
            // MVP：一次性收齐，实际上架数 = 计划数
            int qty = d.getPlanQty();
            d.setActualQty(qty);
            detailMapper.updateById(d);

            // upsert 实时库存
            inventoryMapper.upsertIncrease(d.getSkuId(), d.getLocationId(), qty, operator);

            // 取变动后余额写流水
            WmsInventory inventory = inventoryMapper.selectOne(
                    new LambdaQueryWrapper<WmsInventory>()
                            .eq(WmsInventory::getSkuId, d.getSkuId())
                            .eq(WmsInventory::getLocationId, d.getLocationId()));
            WmsStockRecord record = new WmsStockRecord();
            record.setBizType("IN");
            record.setOrderNo(order.getOrderNo());
            record.setSkuId(d.getSkuId());
            record.setLocationId(d.getLocationId());
            record.setChangeQty(qty);
            record.setBalanceQty(inventory.getQuantity());
            record.setOperator(operator);
            record.setCreateTime(now);
            stockRecordMapper.insert(record);
        }

        order.setStatus(1);
        order.setBizTime(now);
        updateById(order);

        // 通知工作台实时刷新
        ssePublisher.publish("stock-change",
                "{\"type\":\"inbound\",\"orderNo\":\"" + order.getOrderNo() + "\"}");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("只有待收货的入库单才能取消；已收货的请先完成上架");
        }
        order.setStatus(2);
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("只能删除待收货的入库单");
        }
        detailMapper.delete(new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getOrderId, id));
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiveToStaging(Long id) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        if (order.getStatus() != WmsStatus.INBOUND_PENDING_RECEIVE) {
            throw new BizException("只有待收货的入库单才能收货");
        }
        List<WmsInboundDetail> details = requireDetails(id);
        WmsLocation stage = requireStageLocation();

        String operator = currentOperator();
        int received = 0;
        for (WmsInboundDetail d : details) {
            // 一次性按计划数量收货；短收/溢收在后续版本通过逐行录入扩展
            int qty = d.getPlanQty();
            ledger.increase(d.getSkuId(), stage.getId(), qty, StockLedger.RCV, order.getOrderNo(), operator);
            d.setReceivedQty(qty);
            detailMapper.updateById(d);
            received += qty;
        }
        order.setReceivedQty(received);
        order.setStatus(WmsStatus.INBOUND_PUTTING);
        updateById(order);
        ssePublisher.publish("stock-change",
                "{\"type\":\"receive\",\"orderNo\":\"" + order.getOrderNo() + "\"}");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void putAway(Long id, PutAwayDTO dto) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        // 未收货的单据直接上架：先按计划数量收货入暂存区，再执行上架，保证库存与流水可对账
        if (order.getStatus() == WmsStatus.INBOUND_PENDING_RECEIVE) {
            receiveToStaging(id);
        } else if (order.getStatus() != WmsStatus.INBOUND_PUTTING) {
            throw new BizException("该入库单当前状态不能上架");
        }

        List<WmsInboundDetail> details = requireDetails(id);
        Map<Long, WmsInboundDetail> detailMap = new HashMap<>();
        details.forEach(d -> detailMap.put(d.getId(), d));
        WmsLocation stage = requireStageLocation();
        String operator = currentOperator();

        for (PutAwayDTO.Line line : dto.getLines()) {
            WmsInboundDetail d = detailMap.get(line.getDetailId());
            if (d == null) {
                throw new BizException("上架明细不属于该入库单：detailId=" + line.getDetailId());
            }
            long targetId = line.getLocationId() == null ? d.getLocationId() : line.getLocationId();
            WmsLocation target = locationMapper.selectById(targetId);
            if (target == null || target.getStatus() == null || target.getStatus() != 1) {
                throw new BizException("上架库位不存在或已停用，id=" + targetId);
            }
            if (targetId == stage.getId()) {
                throw new BizException("上架库位不能是收货暂存区");
            }
            int remaining = d.getPlanQty() - nvl(d.getPutQty());
            if (line.getPutQty() > remaining) {
                throw new BizException("上架数量超过剩余应上架数量 " + remaining);
            }
            // 暂存区扣减：库存不足返回 -1，抛异常整单回滚
            int balance = ledger.deduct(d.getSkuId(), stage.getId(), line.getPutQty(),
                    StockLedger.MV, order.getOrderNo(), operator);
            if (balance < 0) {
                throw new BizException("收货暂存区库存不足，请确认该入库单已收货");
            }
            ledger.increase(d.getSkuId(), targetId, line.getPutQty(), StockLedger.PUT, order.getOrderNo(), operator);

            d.setPutQty(nvl(d.getPutQty()) + line.getPutQty());
            d.setActualQty(d.getPutQty());
            d.setLocationId(targetId);
            detailMapper.updateById(d);
        }

        boolean allPut = details.stream().allMatch(d -> nvl(d.getPutQty()) >= d.getPlanQty());
        if (allPut) {
            order.setStatus(WmsStatus.INBOUND_DONE);
            order.setBizTime(LocalDateTime.now());
            updateById(order);
        }
        ssePublisher.publish("stock-change",
                "{\"type\":\"putaway\",\"orderNo\":\"" + order.getOrderNo() + "\"}");
    }

    private List<WmsInboundDetail> requireDetails(Long orderId) {
        List<WmsInboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getOrderId, orderId));
        if (details.isEmpty()) {
            throw new BizException("入库单没有明细");
        }
        return details;
    }

    /** 收货暂存库位由升级脚本预置，缺失说明数据库未执行 upgrade_20261206.sql */
    private WmsLocation requireStageLocation() {
        WmsLocation stage = locationMapper.selectOne(new LambdaQueryWrapper<WmsLocation>()
                .eq(WmsLocation::getLocationCode, WmsStatus.STAGE_IN_LOCATION));
        if (stage == null) {
            throw new BizException("未找到收货暂存库位 " + WmsStatus.STAGE_IN_LOCATION
                    + "，请先执行 sql/upgrade_20261206.sql");
        }
        return stage;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private String generateOrderNo() {
        return "IN" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000);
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
