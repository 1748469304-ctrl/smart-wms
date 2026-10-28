package com.xingchen.wms.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.dto.OutboundOrderDTO;
import com.xingchen.wms.dto.OutboundQueryDTO;
import com.xingchen.wms.entity.WmsInventory;
import com.xingchen.wms.entity.WmsLocation;
import com.xingchen.wms.entity.WmsOutboundDetail;
import com.xingchen.wms.entity.WmsOutboundOrder;
import com.xingchen.wms.entity.WmsSku;
import com.xingchen.wms.entity.WmsStockRecord;
import com.xingchen.wms.mapper.WmsInventoryMapper;
import com.xingchen.wms.mapper.WmsLocationMapper;
import com.xingchen.wms.mapper.WmsOutboundDetailMapper;
import com.xingchen.wms.mapper.WmsOutboundOrderMapper;
import com.xingchen.wms.mapper.WmsSkuMapper;
import com.xingchen.wms.mapper.WmsStockRecordMapper;
import com.xingchen.wms.service.OutboundOrderService;
import com.xingchen.wms.vo.OutboundDetailVO;
import com.xingchen.wms.vo.OutboundOrderVO;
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

    @Override
    public IPage<WmsOutboundOrder> pageQuery(OutboundQueryDTO q) {
        LambdaQueryWrapper<WmsOutboundOrder> wrapper = new LambdaQueryWrapper<WmsOutboundOrder>()
                .like(StringUtils.hasText(q.getOrderNo()), WmsOutboundOrder::getOrderNo, q.getOrderNo())
                .eq(q.getStatus() != null, WmsOutboundOrder::getStatus, q.getStatus())
                .orderByDesc(WmsOutboundOrder::getId);
        return page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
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
        order.setStatus(0);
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
        if (order.getStatus() != 0) {
            throw new BizException("只有待发货的出库单才能拣货发货");
        }
        List<WmsOutboundDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        if (details.isEmpty()) {
            throw new BizException("出库单没有明细，无法发货");
        }

        String operator = currentOperator();
        LocalDateTime now = LocalDateTime.now();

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
        }

        order.setStatus(1);
        order.setBizTime(now);
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("只有待发货的出库单才能取消");
        }
        order.setStatus(2);
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        WmsOutboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("出库单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("只能删除待发货的出库单");
        }
        detailMapper.delete(new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getOrderId, id));
        removeById(id);
    }

    private String generateOrderNo() {
        return "OUT" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String currentOperator() {
        try {
            return StpUtil.getLoginIdAsString();
        } catch (Exception e) {
            return "system";
        }
    }
}
