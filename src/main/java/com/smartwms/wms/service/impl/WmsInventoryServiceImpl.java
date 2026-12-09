package com.smartwms.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.dto.InventoryQueryDTO;
import com.smartwms.wms.dto.StockRecordQueryDTO;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import com.smartwms.wms.service.WmsInventoryService;
import com.smartwms.wms.vo.InventoryVO;
import com.smartwms.wms.vo.StockRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WmsInventoryServiceImpl extends ServiceImpl<WmsInventoryMapper, WmsInventory>
        implements WmsInventoryService {

    private final WmsSkuMapper skuMapper;
    private final WmsLocationMapper locationMapper;
    private final WmsStockRecordMapper stockRecordMapper;

    @Override
    public IPage<InventoryVO> pageInventory(InventoryQueryDTO q) {
        LambdaQueryWrapper<WmsInventory> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(q.getSkuKeyword())) {
            List<Long> skuIds = skuMapper.selectList(new LambdaQueryWrapper<WmsSku>()
                            .like(WmsSku::getSkuCode, q.getSkuKeyword())
                            .or().like(WmsSku::getSkuName, q.getSkuKeyword()))
                    .stream().map(WmsSku::getId).toList();
            if (skuIds.isEmpty()) {
                return new Page<>(q.getPageNum(), q.getPageSize(), 0);
            }
            wrapper.in(WmsInventory::getSkuId, skuIds);
        }
        if (StringUtils.hasText(q.getLocationCode())) {
            List<Long> locIds = locationMapper.selectList(new LambdaQueryWrapper<WmsLocation>()
                            .like(WmsLocation::getLocationCode, q.getLocationCode()))
                    .stream().map(WmsLocation::getId).toList();
            if (locIds.isEmpty()) {
                return new Page<>(q.getPageNum(), q.getPageSize(), 0);
            }
            wrapper.in(WmsInventory::getLocationId, locIds);
        }
        // 低库存商品 ID 只查一次，过滤与"零库存虚拟行"两处共用
        List<Long> lowSkuIds = List.of();
        if (Boolean.TRUE.equals(q.getLowStockOnly())) {
            lowSkuIds = baseMapper.selectLowStockSkuIds();
            if (lowSkuIds.isEmpty()) {
                return new Page<>(q.getPageNum(), q.getPageSize(), 0);
            }
            wrapper.in(WmsInventory::getSkuId, lowSkuIds);
        }
        wrapper.orderByDesc(WmsInventory::getUpdateTime);

        IPage<WmsInventory> page = page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
        boolean lowOnly = Boolean.TRUE.equals(q.getLowStockOnly());

        // 仅看低库存时：并入"无库存行"的零库存商品（合计数量为 0，但库存表中无有效行），
        // 否则这类商品在实时库存列表中永远不可见，零库存预警会被漏掉。
        List<InventoryVO> virtualZeroRows = List.of();
        if (lowOnly && page.getCurrent() == 1) {
            List<Long> withRowSkuIds = page.getRecords().stream()
                    .map(WmsInventory::getSkuId).distinct().toList();
            LambdaQueryWrapper<WmsSku> zw = new LambdaQueryWrapper<WmsSku>().in(WmsSku::getId, lowSkuIds);
            if (!withRowSkuIds.isEmpty()) {
                zw.notIn(WmsSku::getId, withRowSkuIds);
            }
            virtualZeroRows = skuMapper.selectList(zw).stream().map(s -> {
                InventoryVO vo = new InventoryVO();
                vo.setId(-s.getId()); // 虚拟行使用唯一负 id，避免与库存行主键冲突
                vo.setSkuId(s.getId());
                vo.setSkuCode(s.getSkuCode());
                vo.setSkuName(s.getSkuName());
                vo.setUnit(s.getUnit());
                vo.setSafetyStock(s.getSafetyStock());
                vo.setQuantity(0);
                vo.setLowStock(true);
                return vo;
            }).toList();
            if (!virtualZeroRows.isEmpty()) {
                page.setTotal(page.getTotal() + virtualZeroRows.size());
            }
        }

        // 库存行记录为空：普通查询无数据，或低库存商品全部为"无库存行"零库存（由虚拟行承接）。
        // 此时不能继续执行 selectBatchIds(空)，否则生成 IN () 导致 SQL 语法错误。
        if (page.getRecords().isEmpty()) {
            if (lowOnly) {
                Page<InventoryVO> zeroPage = new Page<>(q.getPageNum(), q.getPageSize(), page.getTotal());
                zeroPage.setRecords(virtualZeroRows);
                return zeroPage;
            }
            return new Page<>(q.getPageNum(), q.getPageSize(), 0);
        }

        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(
                        page.getRecords().stream().map(WmsInventory::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsSku::getId, s -> s));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(
                        page.getRecords().stream().map(WmsInventory::getLocationId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsLocation::getId, l -> l));

        // 商品维度合计数量（全库位），用于低库存判定，与工作台预警口径一致
        Map<Long, Integer> skuTotalQtyMap = baseMapper.selectList(new LambdaQueryWrapper<WmsInventory>()
                        .in(WmsInventory::getSkuId,
                                page.getRecords().stream().map(WmsInventory::getSkuId).distinct().toList()))
                .stream().collect(Collectors.groupingBy(WmsInventory::getSkuId,
                        Collectors.summingInt(i -> i.getQuantity() == null ? 0 : i.getQuantity())));

        IPage<InventoryVO> result = page.convert(inv -> {
            InventoryVO vo = new InventoryVO();
            vo.setId(inv.getId());
            vo.setSkuId(inv.getSkuId());
            vo.setLocationId(inv.getLocationId());
            vo.setQuantity(inv.getQuantity());
            vo.setVersion(inv.getVersion());
            vo.setUpdateTime(inv.getUpdateTime());
            WmsSku sku = skuMap.get(inv.getSkuId());
            if (sku != null) {
                vo.setSkuCode(sku.getSkuCode());
                vo.setSkuName(sku.getSkuName());
                vo.setUnit(sku.getUnit());
                vo.setSafetyStock(sku.getSafetyStock());
                Integer totalQty = skuTotalQtyMap.getOrDefault(inv.getSkuId(), 0);
                vo.setLowStock(sku.getSafetyStock() != null && sku.getSafetyStock() > 0
                        && totalQty <= sku.getSafetyStock());
            }
            WmsLocation loc = locMap.get(inv.getLocationId());
            if (loc != null) {
                vo.setLocationCode(loc.getLocationCode());
            }
            return vo;
        });

        // 零库存（无库存行）商品置于列表顶部，保证预警可见
        if (!virtualZeroRows.isEmpty()) {
            List<InventoryVO> records = new java.util.ArrayList<>(virtualZeroRows);
            records.addAll(result.getRecords());
            result.setRecords(records);
        }
        return result;
    }

    @Override
    public IPage<StockRecordVO> pageStockRecords(StockRecordQueryDTO q) {
        LambdaQueryWrapper<WmsStockRecord> wrapper = new LambdaQueryWrapper<WmsStockRecord>()
                .eq(StringUtils.hasText(q.getBizType()), WmsStockRecord::getBizType, q.getBizType())
                .like(StringUtils.hasText(q.getOrderNo()), WmsStockRecord::getOrderNo, q.getOrderNo())
                .orderByDesc(WmsStockRecord::getId);

        if (StringUtils.hasText(q.getSkuKeyword())) {
            List<Long> skuIds = skuMapper.selectList(new LambdaQueryWrapper<WmsSku>()
                            .like(WmsSku::getSkuCode, q.getSkuKeyword())
                            .or().like(WmsSku::getSkuName, q.getSkuKeyword()))
                    .stream().map(WmsSku::getId).toList();
            if (skuIds.isEmpty()) {
                return new Page<>(q.getPageNum(), q.getPageSize(), 0);
            }
            wrapper.in(WmsStockRecord::getSkuId, skuIds);
        }

        Page<WmsStockRecord> page = new Page<>(q.getPageNum(), q.getPageSize());
        IPage<WmsStockRecord> recordPage = stockRecordMapper.selectPage(page, wrapper);
        if (recordPage.getRecords().isEmpty()) {
            return new Page<>(q.getPageNum(), q.getPageSize(), recordPage.getTotal());
        }

        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(
                        recordPage.getRecords().stream().map(WmsStockRecord::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsSku::getId, s -> s));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(
                        recordPage.getRecords().stream().map(WmsStockRecord::getLocationId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsLocation::getId, l -> l));

        return recordPage.convert(r -> {
            StockRecordVO vo = new StockRecordVO();
            vo.setId(r.getId());
            vo.setBizType(r.getBizType());
            vo.setOrderNo(r.getOrderNo());
            vo.setSkuId(r.getSkuId());
            vo.setLocationId(r.getLocationId());
            vo.setChangeQty(r.getChangeQty());
            vo.setBalanceQty(r.getBalanceQty());
            vo.setOperator(r.getOperator());
            vo.setCreateTime(r.getCreateTime());
            WmsSku sku = skuMap.get(r.getSkuId());
            if (sku != null) {
                vo.setSkuCode(sku.getSkuCode());
                vo.setSkuName(sku.getSkuName());
            }
            WmsLocation loc = locMap.get(r.getLocationId());
            if (loc != null) {
                vo.setLocationCode(loc.getLocationCode());
            }
            return vo;
        });
    }
}
