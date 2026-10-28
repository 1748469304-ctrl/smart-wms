package com.xingchen.wms.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.dto.InboundOrderDTO;
import com.xingchen.wms.dto.InboundQueryDTO;
import com.xingchen.wms.entity.WmsInboundDetail;
import com.xingchen.wms.entity.WmsInboundOrder;
import com.xingchen.wms.entity.WmsInventory;
import com.xingchen.wms.entity.WmsLocation;
import com.xingchen.wms.entity.WmsSku;
import com.xingchen.wms.entity.WmsStockRecord;
import com.xingchen.wms.mapper.WmsInboundDetailMapper;
import com.xingchen.wms.mapper.WmsInboundOrderMapper;
import com.xingchen.wms.mapper.WmsInventoryMapper;
import com.xingchen.wms.mapper.WmsLocationMapper;
import com.xingchen.wms.mapper.WmsSkuMapper;
import com.xingchen.wms.mapper.WmsStockRecordMapper;
import com.xingchen.wms.service.InboundOrderService;
import com.xingchen.wms.vo.InboundDetailVO;
import com.xingchen.wms.vo.InboundOrderVO;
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
public class InboundOrderServiceImpl extends ServiceImpl<WmsInboundOrderMapper, WmsInboundOrder>
        implements InboundOrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WmsInboundDetailMapper detailMapper;
    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;
    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;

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
        order.setStatus(0);
        order.setTotalQty(merged.values().stream().mapToInt(InboundOrderDTO.Line::getPlanQty).sum());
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
            throw new BizException("只有待上架的入库单才能收货上架");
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
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        WmsInboundOrder order = getById(id);
        if (order == null) {
            throw new BizException("入库单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BizException("只有待上架的入库单才能取消");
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
            throw new BizException("只能删除待上架的入库单");
        }
        detailMapper.delete(new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getOrderId, id));
        removeById(id);
    }

    private String generateOrderNo() {
        return "IN" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    private String currentOperator() {
        try {
            return StpUtil.getLoginIdAsString();
        } catch (Exception e) {
            return "system";
        }
    }
}
