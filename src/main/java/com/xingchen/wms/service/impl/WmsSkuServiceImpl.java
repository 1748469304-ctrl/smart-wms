package com.xingchen.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.dto.SkuQueryDTO;
import com.xingchen.wms.entity.WmsSku;
import com.xingchen.wms.mapper.WmsSkuMapper;
import com.xingchen.wms.service.WmsSkuService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class WmsSkuServiceImpl extends ServiceImpl<WmsSkuMapper, WmsSku> implements WmsSkuService {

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
        save(sku);
    }

    @Override
    public void updateSku(WmsSku sku) {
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
        WmsSku sku = getById(id);
        if (sku == null) {
            throw new BizException("商品不存在");
        }
        sku.setStatus(status);
        updateById(sku);
    }
}
