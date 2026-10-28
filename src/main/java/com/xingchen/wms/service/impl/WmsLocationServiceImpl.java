package com.xingchen.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.dto.LocationQueryDTO;
import com.xingchen.wms.entity.WmsLocation;
import com.xingchen.wms.mapper.WmsLocationMapper;
import com.xingchen.wms.service.WmsLocationService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class WmsLocationServiceImpl extends ServiceImpl<WmsLocationMapper, WmsLocation>
        implements WmsLocationService {

    @Override
    public IPage<WmsLocation> pageQuery(LocationQueryDTO q) {
        LambdaQueryWrapper<WmsLocation> wrapper = new LambdaQueryWrapper<WmsLocation>()
                .like(StringUtils.hasText(q.getLocationCode()), WmsLocation::getLocationCode, q.getLocationCode())
                .eq(StringUtils.hasText(q.getZone()), WmsLocation::getZone, q.getZone())
                .eq(q.getStatus() != null, WmsLocation::getStatus, q.getStatus())
                .orderByAsc(WmsLocation::getLocationCode);
        return page(new Page<>(q.getPageNum(), q.getPageSize()), wrapper);
    }

    @Override
    public List<WmsLocation> listEnabled() {
        return lambdaQuery().eq(WmsLocation::getStatus, 1).orderByAsc(WmsLocation::getLocationCode).list();
    }

    @Override
    public void addLocation(WmsLocation location) {
        long count = lambdaQuery().eq(WmsLocation::getLocationCode, location.getLocationCode()).count();
        if (count > 0) {
            throw new BizException("库位编码已存在：" + location.getLocationCode());
        }
        if (location.getWarehouseId() == null) {
            location.setWarehouseId(1L);
        }
        if (location.getStatus() == null) {
            location.setStatus(1);
        }
        if (location.getCapacity() == null) {
            location.setCapacity(0);
        }
        save(location);
    }

    @Override
    public void updateLocation(WmsLocation location) {
        long count = lambdaQuery()
                .eq(WmsLocation::getLocationCode, location.getLocationCode())
                .ne(WmsLocation::getId, location.getId())
                .count();
        if (count > 0) {
            throw new BizException("库位编码已存在：" + location.getLocationCode());
        }
        updateById(location);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        WmsLocation location = getById(id);
        if (location == null) {
            throw new BizException("库位不存在");
        }
        location.setStatus(status);
        updateById(location);
    }
}
