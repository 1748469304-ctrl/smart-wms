package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwms.wms.dto.InventoryQueryDTO;
import com.smartwms.wms.dto.StockRecordQueryDTO;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.vo.InventoryVO;
import com.smartwms.wms.vo.StockRecordVO;

public interface WmsInventoryService extends IService<WmsInventory> {

    IPage<InventoryVO> pageInventory(InventoryQueryDTO query);

    IPage<StockRecordVO> pageStockRecords(StockRecordQueryDTO query);
}
