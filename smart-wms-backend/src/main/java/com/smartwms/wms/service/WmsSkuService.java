package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwms.wms.dto.SkuQueryDTO;
import com.smartwms.wms.entity.WmsSku;

import java.util.List;

public interface WmsSkuService extends IService<WmsSku> {

    IPage<WmsSku> pageQuery(SkuQueryDTO query);

    List<WmsSku> listEnabled();

    void addSku(WmsSku sku);

    void updateSku(WmsSku sku);

    void changeStatus(Long id, Integer status);
}
