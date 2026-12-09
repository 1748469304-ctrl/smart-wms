package com.smartwms.wms.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * AI 辅助分析专用查询：推荐库位、拣货路线、ABC 分类、周转率、低库存。
 * 只读，不参与任何库存写入。
 */
@Mapper
public interface AiAssistMapper {

    /** 候选库位及其当前存放情况（排除收货暂存位，由服务层打分） */
    @Select("""
            SELECT l.id, l.location_code, l.zone, l.row_no, l.shelf_no, l.capacity, l.allow_mix, l.pick_seq,
                   COALESCE((SELECT SUM(i.quantity) FROM wms_inventory i
                              WHERE i.location_id = l.id AND i.del_flag = 0), 0) AS used_qty,
                   COALESCE((SELECT i.quantity FROM wms_inventory i
                              WHERE i.location_id = l.id AND i.sku_id = #{skuId} AND i.del_flag = 0), 0) AS same_sku_qty,
                   (SELECT COUNT(DISTINCT i.sku_id) FROM wms_inventory i
                     WHERE i.location_id = l.id AND i.del_flag = 0 AND i.quantity > 0) AS sku_cnt
            FROM wms_location l
            WHERE l.del_flag = 0 AND l.status = 1 AND l.location_code <> 'STAGE-IN'
            ORDER BY l.pick_seq, l.id
            """)
    List<Map<String, Object>> listCandidateLocations(@Param("skuId") Long skuId);

    /** 与该商品同分类的商品，主要存放在哪个库区（按库存量取最大的库区） */
    @Select("""
            SELECT l.zone, SUM(i.quantity) AS qty
            FROM wms_inventory i
            JOIN wms_sku s ON s.id = i.sku_id AND s.del_flag = 0
            JOIN wms_location l ON l.id = i.location_id AND l.del_flag = 0
            WHERE i.del_flag = 0 AND i.quantity > 0 AND s.category = #{category}
            GROUP BY l.zone
            ORDER BY qty DESC
            LIMIT 1
            """)
    Map<String, Object> mainZoneOfCategory(@Param("category") String category);

    @Select("SELECT * FROM wms_sku WHERE id = #{skuId} AND del_flag = 0")
    Map<String, Object> selectSku(@Param("skuId") Long skuId);

    /** 波次内未完成的拣货任务，按库位拣货顺序排列 */
    @Select("""
            SELECT t.id AS task_id, t.sku_id, s.sku_code, s.sku_name, t.pick_qty, t.picked_qty,
                   l.location_code, l.zone, l.row_no, l.shelf_no, t.pick_seq
            FROM wms_pick_task t
            JOIN wms_sku s ON s.id = t.sku_id
            JOIN wms_location l ON l.id = t.location_id
            WHERE t.wave_id = #{waveId} AND t.del_flag = 0 AND t.status IN (0, 1)
            ORDER BY t.pick_seq, l.row_no + 0, l.shelf_no + 0, t.id
            """)
    List<Map<String, Object>> listWaveTasks(@Param("waveId") Long waveId);

    /** 期间出库量按商品汇总（ABC 分类与周转率共用） */
    @Select("""
            SELECT r.sku_id, s.sku_code, s.sku_name, s.category,
                   COALESCE(SUM(CASE WHEN r.biz_type = 'OUT' THEN -r.change_qty ELSE 0 END), 0) AS out_qty,
                   COALESCE(SUM(CASE WHEN r.biz_type IN ('IN', 'RCV') THEN r.change_qty ELSE 0 END), 0) AS in_qty,
                   COALESCE(SUM(r.change_qty), 0) AS net_qty,
                   COUNT(DISTINCT CASE WHEN r.biz_type = 'OUT' THEN r.order_no END) AS out_times
            FROM wms_stock_record r
            JOIN wms_sku s ON s.id = r.sku_id AND s.del_flag = 0
            WHERE r.create_time >= #{start}
            GROUP BY r.sku_id, s.sku_code, s.sku_name, s.category
            """)
    List<Map<String, Object>> skuMovement(@Param("start") LocalDateTime start);

    /** 各商品当前总库存 */
    @Select("""
            SELECT i.sku_id, SUM(i.quantity) AS qty, COUNT(*) AS location_cnt
            FROM wms_inventory i
            WHERE i.del_flag = 0 AND i.quantity > 0
            GROUP BY i.sku_id
            """)
    List<Map<String, Object>> skuTotalQty();

    /** 低库存：现存量不高于安全库存的商品 */
    @Select("""
            SELECT s.id AS sku_id, s.sku_code, s.sku_name, s.category, s.safety_stock,
                   COALESCE(SUM(i.quantity), 0) AS qty
            FROM wms_sku s
            LEFT JOIN wms_inventory i ON i.sku_id = s.id AND i.del_flag = 0 AND i.quantity > 0
            WHERE s.del_flag = 0 AND s.status = 1
            GROUP BY s.id, s.sku_code, s.sku_name, s.category, s.safety_stock
            HAVING qty <= s.safety_stock
            ORDER BY qty - s.safety_stock ASC
            """)
    List<Map<String, Object>> listLowStock();
}
