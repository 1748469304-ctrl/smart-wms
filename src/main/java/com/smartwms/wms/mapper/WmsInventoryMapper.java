package com.smartwms.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwms.wms.entity.WmsInventory;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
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

    /**
     * 盘点调整：按差异增减库存（盘盈为正、盘亏为负）。
     * 带 quantity + diff >= 0 条件保证调整后不为负，影响行数 0 即库存不足或行不存在，由事务回滚。
     */
    @Update("""
            UPDATE wms_inventory
            SET quantity    = quantity + #{diff},
                version     = version + 1,
                update_time = NOW(),
                update_by   = #{operator}
            WHERE sku_id = #{skuId}
              AND location_id = #{locationId}
              AND quantity + #{diff} >= 0
              AND del_flag = 0
            """)
    int adjustWithCheck(@Param("skuId") Long skuId,
                        @Param("locationId") Long locationId,
                        @Param("diff") Integer diff,
                        @Param("operator") String operator);

    /**
     * 低库存商品 ID 集合（商品维度：该商品全库位合计数量 ≤ 安全库存阈值），
     * 供库存页"仅看低库存"过滤，与工作台低库存预警口径保持一致。
     * 以 wms_sku 为主表 LEFT JOIN 库存：库存为零（含无库存行的商品）同样纳入预警。
     */
    @Select("""
            SELECT s.id
            FROM wms_sku s
            LEFT JOIN wms_inventory i ON i.sku_id = s.id AND i.del_flag = 0
            WHERE s.del_flag = 0
              AND s.safety_stock > 0
            GROUP BY s.id
            HAVING COALESCE(SUM(i.quantity), 0) <= MAX(s.safety_stock)
            """)
    java.util.List<Long> selectLowStockSkuIds();
}
