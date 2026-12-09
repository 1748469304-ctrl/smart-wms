package com.smartwms.wms.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 智能报表聚合查询（只读）。
 * 库龄以「该商品在该库位最近一次正向流水时间」近似；
 * 入库量含直接入库(IN)与收货入暂存(RCV)，出库量为拣货出库(OUT)，调拨与盘点不计入出入库量。
 */
@Mapper
public interface ReportMapper {

    /** 库存报表：按商品分类汇总 */
    @Select("""
            SELECT t.name AS name, COUNT(DISTINCT t.sku_id) AS sku_count,
                   COALESCE(SUM(t.quantity), 0) AS total_qty,
                   COALESCE(SUM(CASE WHEN t.last_in >= DATE_SUB(NOW(), INTERVAL 30 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_0_30,
                   COALESCE(SUM(CASE WHEN t.last_in < DATE_SUB(NOW(), INTERVAL 30 DAY)
                                      AND t.last_in >= DATE_SUB(NOW(), INTERVAL 90 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_31_90,
                   COALESCE(SUM(CASE WHEN t.last_in < DATE_SUB(NOW(), INTERVAL 90 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_90_plus
            FROM (
                SELECT i.sku_id, i.quantity, COALESCE(s.category, '未分类') AS name,
                       (SELECT MAX(r.create_time) FROM wms_stock_record r
                         WHERE r.sku_id = i.sku_id AND r.location_id = i.location_id AND r.change_qty > 0) AS last_in
                FROM wms_inventory i
                JOIN wms_sku s ON s.id = i.sku_id AND s.del_flag = 0
                WHERE i.del_flag = 0 AND i.quantity > 0
            ) t
            GROUP BY t.name
            ORDER BY total_qty DESC
            """)
    List<Map<String, Object>> stockByCategory();

    /** 库存报表：按货主汇总 */
    @Select("""
            SELECT t.name AS name, COUNT(DISTINCT t.sku_id) AS sku_count,
                   COALESCE(SUM(t.quantity), 0) AS total_qty,
                   COALESCE(SUM(CASE WHEN t.last_in >= DATE_SUB(NOW(), INTERVAL 30 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_0_30,
                   COALESCE(SUM(CASE WHEN t.last_in < DATE_SUB(NOW(), INTERVAL 30 DAY)
                                      AND t.last_in >= DATE_SUB(NOW(), INTERVAL 90 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_31_90,
                   COALESCE(SUM(CASE WHEN t.last_in < DATE_SUB(NOW(), INTERVAL 90 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_90_plus
            FROM (
                SELECT i.sku_id, i.quantity, COALESCE(o.owner_name, '未指定货主') AS name,
                       (SELECT MAX(r.create_time) FROM wms_stock_record r
                         WHERE r.sku_id = i.sku_id AND r.location_id = i.location_id AND r.change_qty > 0) AS last_in
                FROM wms_inventory i
                JOIN wms_sku s ON s.id = i.sku_id AND s.del_flag = 0
                LEFT JOIN wms_owner o ON o.id = s.owner_id
                WHERE i.del_flag = 0 AND i.quantity > 0
            ) t
            GROUP BY t.name
            ORDER BY total_qty DESC
            """)
    List<Map<String, Object>> stockByOwner();

    /** 库存报表：按库区汇总 */
    @Select("""
            SELECT t.name AS name, COUNT(DISTINCT t.sku_id) AS sku_count,
                   COALESCE(SUM(t.quantity), 0) AS total_qty,
                   COALESCE(SUM(CASE WHEN t.last_in >= DATE_SUB(NOW(), INTERVAL 30 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_0_30,
                   COALESCE(SUM(CASE WHEN t.last_in < DATE_SUB(NOW(), INTERVAL 30 DAY)
                                      AND t.last_in >= DATE_SUB(NOW(), INTERVAL 90 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_31_90,
                   COALESCE(SUM(CASE WHEN t.last_in < DATE_SUB(NOW(), INTERVAL 90 DAY) THEN t.quantity ELSE 0 END), 0) AS qty_90_plus
            FROM (
                SELECT i.sku_id, i.quantity, COALESCE(l.zone, '未分区') AS name,
                       (SELECT MAX(r.create_time) FROM wms_stock_record r
                         WHERE r.sku_id = i.sku_id AND r.location_id = i.location_id AND r.change_qty > 0) AS last_in
                FROM wms_inventory i
                JOIN wms_sku s ON s.id = i.sku_id AND s.del_flag = 0
                LEFT JOIN wms_location l ON l.id = i.location_id
                WHERE i.del_flag = 0 AND i.quantity > 0
            ) t
            GROUP BY t.name
            ORDER BY total_qty DESC
            """)
    List<Map<String, Object>> stockByZone();

    /**
     * 出入库明细分页：以库存流水为源，联查商品与库位。
     * 三个可选条件传空串表示不过滤，由 Service 保证非 null。
     */
    @Select("""
            SELECT r.id, r.biz_type, r.order_no, s.sku_code, s.sku_name, l.location_code,
                   r.change_qty, r.balance_qty, r.operator, r.create_time
            FROM wms_stock_record r
            JOIN wms_sku s ON s.id = r.sku_id
            LEFT JOIN wms_location l ON l.id = r.location_id
            WHERE r.create_time >= #{start} AND r.create_time < #{end}
              AND (#{bizType} = '' OR r.biz_type = #{bizType})
              AND (#{keyword} = '' OR s.sku_code LIKE CONCAT('%', #{keyword}, '%')
                   OR s.sku_name LIKE CONCAT('%', #{keyword}, '%'))
              AND (#{orderNo} = '' OR r.order_no LIKE CONCAT('%', #{orderNo}, '%'))
            ORDER BY r.id DESC
            """)
    IPage<Map<String, Object>> pageMovement(Page<?> page,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end,
                                            @Param("bizType") String bizType,
                                            @Param("keyword") String keyword,
                                            @Param("orderNo") String orderNo);

    /** 出入库趋势；fmt 只允许 Service 白名单中的 '%Y-%m-%d' 或 '%Y-%m' */
    @Select("""
            SELECT DATE_FORMAT(create_time, '${fmt}') AS d,
                   COALESCE(SUM(CASE WHEN biz_type IN ('IN', 'RCV') THEN change_qty ELSE 0 END), 0) AS in_qty,
                   COALESCE(SUM(CASE WHEN biz_type = 'OUT' THEN -change_qty ELSE 0 END), 0) AS out_qty,
                   COALESCE(SUM(CASE WHEN biz_type = 'PUT' THEN change_qty ELSE 0 END), 0) AS put_qty
            FROM wms_stock_record
            WHERE create_time >= #{start}
            GROUP BY DATE_FORMAT(create_time, '${fmt}')
            ORDER BY d
            """)
    List<Map<String, Object>> ioTrend(@Param("start") LocalDateTime start, @Param("fmt") String fmt);

    /** 期间出库量 TOP10 商品 */
    @Select("""
            SELECT s.sku_code, s.sku_name, COALESCE(SUM(-r.change_qty), 0) AS out_qty
            FROM wms_stock_record r
            JOIN wms_sku s ON s.id = r.sku_id
            WHERE r.biz_type = 'OUT' AND r.create_time >= #{start}
            GROUP BY s.id, s.sku_code, s.sku_name
            ORDER BY out_qty DESC
            LIMIT 10
            """)
    List<Map<String, Object>> topOutboundSkus(@Param("start") LocalDateTime start);

    /** 期间各货主出入库量对比（流水经单号关联回入库单/出库单取得货主） */
    @Select("""
            SELECT COALESCE(o.owner_name, '未指定货主') AS owner_name,
                   COALESCE(SUM(CASE WHEN r.biz_type IN ('IN', 'RCV') THEN r.change_qty ELSE 0 END), 0) AS in_qty,
                   COALESCE(SUM(CASE WHEN r.biz_type = 'OUT' THEN -r.change_qty ELSE 0 END), 0) AS out_qty
            FROM wms_stock_record r
            LEFT JOIN wms_inbound_order io ON io.order_no = r.order_no
            LEFT JOIN wms_outbound_order oo ON oo.order_no = r.order_no
            LEFT JOIN wms_owner o ON o.id = COALESCE(io.owner_id, oo.owner_id)
            WHERE r.create_time >= #{start}
              AND r.biz_type IN ('IN', 'RCV', 'OUT')
            GROUP BY o.owner_name
            ORDER BY in_qty DESC
            """)
    List<Map<String, Object>> ownerStat(@Param("start") LocalDateTime start);
}
