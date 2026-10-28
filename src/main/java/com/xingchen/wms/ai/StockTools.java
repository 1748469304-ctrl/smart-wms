package com.xingchen.wms.ai;

import com.xingchen.wms.dto.InventoryQueryDTO;
import com.xingchen.wms.service.WmsInventoryService;
import com.xingchen.wms.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 大模型函数调用工具：把实时库存查询能力注册给 ChatClient，
 * 模型在被问到库存时自动决定调用，杜绝编造数字。
 */
@Component
@RequiredArgsConstructor
public class StockTools {

    private final WmsInventoryService inventoryService;

    @Tool(description = "按商品编码或商品名称关键字查询该商品在各个库位的实时库存数量；入参是商品关键字，例如 A4纸、SKU1001、鼠标")
    public String queryStock(String skuKeyword) {
        InventoryQueryDTO q = new InventoryQueryDTO();
        q.setPageNum(1);
        q.setPageSize(20);
        q.setSkuKeyword(skuKeyword);
        List<InventoryVO> list = inventoryService.pageInventory(q).getRecords();

        if (list.isEmpty()) {
            return "未查询到与「" + skuKeyword + "」相关的商品库存，可能商品未建档或从无入库记录。";
        }
        return list.stream()
                .map(x -> String.format("%s（%s）在库位 %s 的实时库存为 %d %s，数据版本号 %d",
                        x.getSkuCode(), x.getSkuName(), x.getLocationCode(),
                        x.getQuantity(), x.getUnit() == null ? "件" : x.getUnit(), x.getVersion()))
                .collect(Collectors.joining("\n"));
    }
}
