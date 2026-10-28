package com.xingchen.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xingchen.wms.common.result.R;
import com.xingchen.wms.dto.InventoryQueryDTO;
import com.xingchen.wms.dto.StockRecordQueryDTO;
import com.xingchen.wms.service.WmsInventoryService;
import com.xingchen.wms.vo.InventoryVO;
import com.xingchen.wms.vo.StockRecordVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "库存管理")
@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class WmsInventoryController {

    private final WmsInventoryService inventoryService;

    @Operation(summary = "实时库存分页查询")
    @GetMapping("/page")
    public R<IPage<InventoryVO>> page(InventoryQueryDTO query) {
        return R.ok(inventoryService.pageInventory(query));
    }

    @Operation(summary = "库存流水分页查询")
    @GetMapping("/record/page")
    public R<IPage<StockRecordVO>> recordPage(StockRecordQueryDTO query) {
        return R.ok(inventoryService.pageStockRecords(query));
    }
}
