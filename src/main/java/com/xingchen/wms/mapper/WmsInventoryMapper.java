package com.xingchen.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingchen.wms.entity.WmsInventory;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface WmsInventoryMapper extends BaseMapper<WmsInventory> {

    /**
     * 入库累加：库存不存在则插入，存在则在唯一键 (sku_id, location_id) 上累加。
     * 数据库层面保证并发入库不产生重复库存行。
     */
    @Insert("""
            INSERT INTO wms_inventory
                (sku_id, location_id, quantity, version, create_time, update_time, create_by, update_by, del_flag)
            VALUES
                (#{skuId}, #{locationId}, #{qty}, 0, NOW(), NOW(), #{operator}, #{operator}, 0)
            ON DUPLICATE KEY UPDATE
                quantity    = quantity + #{qty},
                version     = version + 1,
                update_time = NOW(),
                update_by   = #{operator}
            """)
    int upsertIncrease(@Param("skuId") Long skuId,
                       @Param("locationId") Long locationId,
                       @Param("qty") Integer qty,
                       @Param("operator") String operator);

    /**
     * 出库扣减：带 quantity >= ? 条件，影响行数 0 即库存不足，由事务回滚防超卖。
     */
    @Update("""
            UPDATE wms_inventory
            SET quantity    = quantity - #{qty},
                version     = version + 1,
                update_time = NOW(),
                update_by   = #{operator}
            WHERE sku_id = #{skuId}
              AND location_id = #{locationId}
              AND quantity >= #{qty}
              AND del_flag = 0
            """)
    int deductWithCheck(@Param("skuId") Long skuId,
                        @Param("locationId") Long locationId,
                        @Param("qty") Integer qty,
                        @Param("operator") String operator);
}
