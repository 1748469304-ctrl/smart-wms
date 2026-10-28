package com.xingchen.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.dto.InventoryQueryDTO;
import com.xingchen.wms.dto.StockRecordQueryDTO;
import com.xingchen.wms.entity.WmsInventory;
import com.xingchen.wms.entity.WmsLocation;
import com.xingchen.wms.entity.WmsSku;
import com.xingchen.wms.entity.WmsStockRecord;
import com.xingchen.wms.mapper.WmsInventoryMapper;
import com.xingchen.wms.mapper.WmsLocationMapper;
import com.xingchen.wms.mapper.WmsSkuMapper;
import com.xingchen.wms.mapper.WmsStockRecordMapper;
import com.xingchen.wms.service.WmsInventoryService;
import com.xingchen.wms.vo.InventoryVO;
import com.xingchen.wms.vo.StockRecordVO;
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
        wrapper.orderByDesc(WmsInventory::getUpdateTime);

        IPage<WmsInventory> page = page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
        if (page.getRecords().isEmpty()) {
            return new Page<>(q.getPageNum(), q.getPageSize(), 0);
        }

        Map<Long, WmsSku> skuMap = skuMapper.selectBatchIds(
                        page.getRecords().stream().map(WmsInventory::getSkuId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsSku::getId, s -> s));
        Map<Long, WmsLocation> locMap = locationMapper.selectBatchIds(
                        page.getRecords().stream().map(WmsInventory::getLocationId).distinct().toList())
                .stream().collect(Collectors.toMap(WmsLocation::getId, l -> l));

        return page.convert(inv -> {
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
            }
            WmsLocation loc = locMap.get(inv.getLocationId());
            if (loc != null) {
                vo.setLocationCode(loc.getLocationCode());
            }
            return vo;
        });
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
