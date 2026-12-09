package com.smartwms.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.common.exception.BizException;
import com.smartwms.wms.dto.LocationQueryDTO;
import com.smartwms.wms.entity.WmsInboundDetail;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsLocation;
import com.smartwms.wms.entity.WmsOutboundDetail;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.mapper.WmsInboundDetailMapper;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsLocationMapper;
import com.smartwms.wms.mapper.WmsOutboundDetailMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import com.smartwms.wms.service.WmsLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WmsLocationServiceImpl extends ServiceImpl<WmsLocationMapper, WmsLocation>
        implements WmsLocationService {

    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;
    private final WmsInboundDetailMapper inboundDetailMapper;
    private final WmsOutboundDetailMapper outboundDetailMapper;

    @Override
    public IPage<WmsLocation> pageQuery(LocationQueryDTO q) {
        LambdaQueryWrapper<WmsLocation> wrapper = new LambdaQueryWrapper<WmsLocation>()
                .like(StringUtils.hasText(q.getLocationCode()), WmsLocation::getLocationCode, q.getLocationCode())
                .like(StringUtils.hasText(q.getZone()), WmsLocation::getZone, q.getZone())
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
        if (location.getId() == null || getById(location.getId()) == null) {
            throw new BizException("库位不存在，无法修改");
        }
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
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态值非法，只允许 0(停用) 或 1(启用)");
        }
        WmsLocation location = getById(id);
        if (location == null) {
            throw new BizException("库位不存在");
        }
        location.setStatus(status);
        updateById(location);
    }

    /**
     * 被库存、流水或出入库单据引用的库位禁止删除，避免台账断链；
     * 不再使用的库位应做停用处理。
     */
    @Override
    public boolean removeById(Serializable id) {
        long locationId = Long.parseLong(id.toString());
        long refCount = inventoryMapper.selectCount(
                        new LambdaQueryWrapper<WmsInventory>().eq(WmsInventory::getLocationId, locationId))
                + stockRecordMapper.selectCount(
                        new LambdaQueryWrapper<WmsStockRecord>().eq(WmsStockRecord::getLocationId, locationId))
                + inboundDetailMapper.selectCount(
                        new LambdaQueryWrapper<WmsInboundDetail>().eq(WmsInboundDetail::getLocationId, locationId))
                + outboundDetailMapper.selectCount(
                        new LambdaQueryWrapper<WmsOutboundDetail>().eq(WmsOutboundDetail::getLocationId, locationId));
        if (refCount > 0) {
            throw new BizException("该库位已存在库存、流水或出入库单据，不能删除；如不再使用请停用");
        }
        return super.removeById(id);
    }
}
