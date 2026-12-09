package com.smartwms.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.dto.SkuQueryDTO;
import com.smartwms.wms.entity.WmsInboundDetail;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsOutboundDetail;
import com.smartwms.wms.entity.WmsSku;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.mapper.WmsInboundDetailMapper;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsOutboundDetailMapper;
import com.smartwms.wms.mapper.WmsSkuMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import com.smartwms.wms.service.WmsSkuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WmsSkuServiceImpl extends ServiceImpl<WmsSkuMapper, WmsSku> implements WmsSkuService {

    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;
    private final WmsInboundDetailMapper inboundDetailMapper;
    private final WmsOutboundDetailMapper outboundDetailMapper;

    @Override
    public IPage<WmsSku> pageQuery(SkuQueryDTO q) {
        LambdaQueryWrapper<WmsSku> wrapper = new LambdaQueryWrapper<WmsSku>()
                .like(StringUtils.hasText(q.getSkuCode()), WmsSku::getSkuCode, q.getSkuCode())
                .like(StringUtils.hasText(q.getSkuName()), WmsSku::getSkuName, q.getSkuName())
                .eq(q.getStatus() != null, WmsSku::getStatus, q.getStatus())
                .orderByDesc(WmsSku::getUpdateTime);
        return page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
    }

    @Override
    public List<WmsSku> listEnabled() {
        return lambdaQuery().eq(WmsSku::getStatus, 1).orderByAsc(WmsSku::getSkuCode).list();
    }

    @Override
    public void addSku(WmsSku sku) {
        long count = lambdaQuery().eq(WmsSku::getSkuCode, sku.getSkuCode()).count();
        if (count > 0) {
            throw new BizException("商品编码已存在：" + sku.getSkuCode());
        }
        if (sku.getStatus() == null) {
            sku.setStatus(1);
        }
        if (sku.getSafetyStock() == null) {
            sku.setSafetyStock(0);
        }
        save(sku);
    }

    @Override
    public void updateSku(WmsSku sku) {
        if (sku.getId() == null || getById(sku.getId()) == null) {
            throw new BizException("商品不存在，无法修改");
        }
        long count = lambdaQuery()
                .eq(WmsSku::getSkuCode, sku.getSkuCode())
                .ne(WmsSku::getId, sku.getId())
                .count();
        if (count > 0) {
            throw new BizException("商品编码已存在：" + sku.getSkuCode());
        }
        updateById(sku);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态值非法，只允许 0(停用) 或 1(启用)");
        }
        WmsSku sku = getById(id);
        if (sku == null) {
            throw new BizException("商品不存在");
        }
        sku.setStatus(status);
        updateById(sku);
    }

    /**
     * 被库存、流水或出入库单据引用的商品禁止删除，避免台账断链与界面空字段；
     * 不再使用的商品应做停用处理。
     */
    @Override
    public boolean removeById(Serializable id) {
        long skuId = Long.parseLong(id.toString());
        long refCount = inventoryMapper.selectCount(
                        new LambdaQueryWrapper<WmsInventory>().eq(WmsInventory::getSkuId, skuId))
                + stockRecordMapper.selectCount(
                        new LambdaQueryWrapper<WmsStockRecord>().eq(WmsStockRecord::getSkuId, skuId))
                + inboundDetailMapper.selectCount(
                        new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getSkuId, skuId))
                + outboundDetailMapper.selectCount(
                        new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getSkuId, skuId));
        if (refCount > 0) {
            throw new BizException("该商品已存在库存、流水或出入库单据，不能删除；如不再使用请停用");
        }
        return super.removeById(id);
    }
}
