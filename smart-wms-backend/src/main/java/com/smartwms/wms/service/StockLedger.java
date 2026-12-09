package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartwms.wms.entity.WmsInventory;
import com.smartwms.wms.entity.WmsStockRecord;
import com.smartwms.wms.mapper.WmsInventoryMapper;
import com.smartwms.wms.mapper.WmsStockRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 库存台账：所有库存变动统一经此处「改库存 + 写流水」，
 * 保证任意 (商品, 库位) 的库存数量恒等于其流水 change_qty 之和（对账口径）。
 * 调用方必须处于事务内，库存不足时由调用方抛出业务异常触发回滚。
 */
@Component
@RequiredArgsConstructor
public class StockLedger {

    public static final String IN = "IN";
    public static final String RCV = "RCV";
    public static final String PUT = "PUT";
    public static final String MV = "MV";
    public static final String OUT = "OUT";
    public static final String TR_OUT = "TR_OUT";
    public static final String TR_IN = "TR_IN";

    private final WmsInventoryMapper inventoryMapper;
    private final WmsStockRecordMapper stockRecordMapper;

    /** 增加库存（不存在则插入）并写正向流水，返回变动后余额 */
    public int increase(Long skuId, Long locationId, int qty, String bizType, String orderNo, String operator) {
        if (qty <= 0) {
            throw new IllegalArgumentException("入库数量必须大于 0");
        }
        inventoryMapper.upsertIncrease(skuId, locationId, qty, operator);
        return write(bizType, orderNo, skuId, locationId, qty, operator);
    }

    /**
     * 条件扣减库存并写负向流水，返回变动后余额；
     * 库存不足时不扣减、不写流水，返回 -1，由调用方抛异常回滚。
     */
    public int deduct(Long skuId, Long locationId, int qty, String bizType, String orderNo, String operator) {
        if (qty <= 0) {
            throw new IllegalArgumentException("扣减数量必须大于 0");
        }
        int affected = inventoryMapper.deductWithCheck(skuId, locationId, qty, operator);
        if (affected == 0) {
            return -1;
        }
        return write(bizType, orderNo, skuId, locationId, -qty, operator);
    }

    /** 写一条流水，余额取该 (商品, 库位) 当前库存 */
    private int write(String bizType, String orderNo, Long skuId, Long locationId, int changeQty, String operator) {
        WmsInventory inventory = inventoryMapper.selectOne(new LambdaQueryWrapper<WmsInventory>()
                .eq(WmsInventory::getSkuId, skuId)
                .eq(WmsInventory::getLocationId, locationId));
        int balance = inventory == null || inventory.getQuantity() == null ? 0 : inventory.getQuantity();
        WmsStockRecord record = new WmsStockRecord();
        record.setBizType(bizType);
        record.setOrderNo(orderNo);
        record.setSkuId(skuId);
        record.setLocationId(locationId);
        record.setChangeQty(changeQty);
        record.setBalanceQty(balance);
        record.setOperator(operator);
        record.setCreateTime(LocalDateTime.now());
        stockRecordMapper.insert(record);
        return balance;
    }
}
