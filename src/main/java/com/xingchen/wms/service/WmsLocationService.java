package com.xingchen.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xingchen.wms.dto.LocationQueryDTO;
import com.xingchen.wms.entity.WmsLocation;

import java.util.List;

public interface WmsLocationService extends IService<WmsLocation> {

    IPage<WmsLocation> pageQuery(LocationQueryDTO query);

    List<WmsLocation> listEnabled();

    void addLocation(WmsLocation location);

    void updateLocation(WmsLocation location);

    void changeStatus(Long id, Integer status);
}
