package com.xingchen.wms.mapper;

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

    /** 全部在库库存件数合计 */
    @Select("SELECT COALESCE(SUM(quantity), 0) FROM wms_inventory WHERE del_flag = 0")
    Long sumStockQuantity();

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
}
