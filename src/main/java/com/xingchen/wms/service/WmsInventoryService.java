package com.xingchen.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xingchen.wms.dto.InventoryQueryDTO;
import com.xingchen.wms.dto.StockRecordQueryDTO;
import com.xingchen.wms.entity.WmsInventory;
import com.xingchen.wms.vo.InventoryVO;
import com.xingchen.wms.vo.StockRecordVO;

public interface WmsInventoryService extends IService<WmsInventory> {

    IPage<InventoryVO> pageInventory(InventoryQueryDTO query);

    IPage<StockRecordVO> pageStockRecords(StockRecordQueryDTO query);
}
