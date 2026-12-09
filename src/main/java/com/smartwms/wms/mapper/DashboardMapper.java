package com.smartwms.wms.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 工作台看板聚合查询（只做只读统计，手写聚合 SQL）
 */
@Mapper
public interface DashboardMapper {

    /**
     * 工作台 7 项卡片指标合并为一次往返查询。
     * 今日口径用 create_time >= 当天零点 AND < 次日零点 的范围条件，可命中 create_time 索引；
     * 原先的 DATE(create_time) = CURDATE() 会让列上函数失效，只能全表扫描。
     */
    @Select("""
            SELECT
                (SELECT COUNT(*) FROM wms_sku WHERE del_flag = 0) AS sku_count,
                (SELECT COUNT(*) FROM wms_location WHERE del_flag = 0) AS location_count,
                (SELECT COALESCE(SUM(quantity), 0) FROM wms_inventory WHERE del_flag = 0) AS total_stock,
                (SELECT COUNT(*) FROM wms_inbound_order
                  WHERE del_flag = 0 AND create_time >= CURDATE()
                    AND create_time < CURDATE() + INTERVAL 1 DAY) AS today_inbound,
                (SELECT COUNT(*) FROM wms_outbound_order
                  WHERE del_flag = 0 AND create_time >= CURDATE()
                    AND create_time < CURDATE() + INTERVAL 1 DAY) AS today_outbound,
                (SELECT COUNT(*) FROM wms_inbound_order WHERE del_flag = 0 AND status IN (0, 3)) AS pending_inbound,
                (SELECT COUNT(*) FROM wms_outbound_order WHERE del_flag = 0 AND status IN (0, 3, 4, 5)) AS pending_outbound
            """)
    Map<String, Object> countSummary();

    /** 指定日期以来每天的入库单数 */
    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS d, COUNT(*) AS c
            FROM wms_inbound_order
            WHERE del_flag = 0 AND create_time >= #{start}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            """)
    List<Map<String, Object>> countInboundByDay(LocalDate start);

    /** 指定日期以来每天的出库单数 */
    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS d, COUNT(*) AS c
            FROM wms_outbound_order
            WHERE del_flag = 0 AND create_time >= #{start}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            """)
    List<Map<String, Object>> countOutboundByDay(LocalDate start);

    /** 分类库存占比（按分类汇总库存件数） */
    @Select("""
            SELECT COALESCE(s.category, '未分类') AS category, COALESCE(SUM(i.quantity), 0) AS qty
            FROM wms_inventory i
            JOIN wms_sku s ON s.id = i.sku_id
            WHERE i.del_flag = 0 AND s.del_flag = 0
            GROUP BY s.category
            ORDER BY qty DESC
            """)
    List<Map<String, Object>> sumStockByCategory();

    /** 库存 TOP10 商品 */
    @Select("""
            SELECT s.sku_code AS sku_code, s.sku_name AS sku_name, COALESCE(SUM(i.quantity), 0) AS qty
            FROM wms_inventory i
            JOIN wms_sku s ON s.id = i.sku_id
            WHERE i.del_flag = 0 AND s.del_flag = 0
            GROUP BY s.id, s.sku_code, s.sku_name
            ORDER BY qty DESC
            LIMIT 10
            """)
    List<Map<String, Object>> topStockSkus();

    /** 低库存商品清单（按商品汇总库存 ≤ 安全库存，库存不足升序） */
    @Select("""
            SELECT s.sku_code AS sku_code, s.sku_name AS sku_name,
                   s.safety_stock AS safety_stock, COALESCE(SUM(i.quantity), 0) AS total_qty
            FROM wms_sku s
            LEFT JOIN wms_inventory i ON i.sku_id = s.id AND i.del_flag = 0
            WHERE s.del_flag = 0 AND s.safety_stock > 0
            GROUP BY s.id, s.sku_code, s.sku_name, s.safety_stock
            HAVING COALESCE(SUM(i.quantity), 0) <= s.safety_stock
            ORDER BY total_qty ASC
            LIMIT 10
            """)
    List<Map<String, Object>> listLowStock();

    /** 低库存商品数 */
    @Select("""
            SELECT COUNT(*)
            FROM (
                SELECT s.id
                FROM wms_sku s
                LEFT JOIN wms_inventory i ON i.sku_id = s.id AND i.del_flag = 0
                WHERE s.del_flag = 0 AND s.safety_stock > 0
                GROUP BY s.id
                HAVING COALESCE(SUM(i.quantity), 0) <= MAX(s.safety_stock)
            ) t
            """)
    Long countLowStock();
}
