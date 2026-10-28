package com.xingchen.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xingchen.wms.dto.InboundOrderDTO;
import com.xingchen.wms.dto.InboundQueryDTO;
import com.xingchen.wms.entity.WmsInboundOrder;
import com.xingchen.wms.vo.InboundOrderVO;

public interface InboundOrderService extends IService<WmsInboundOrder> {

    IPage<WmsInboundOrder> pageQuery(InboundQueryDTO query);

    InboundOrderVO getDetail(Long id);

    Long createOrder(InboundOrderDTO dto);

    /** 收货上架：写库存、记流水、翻转单据状态，单事务 */
    void receive(Long id);

    void cancel(Long id);

    void deleteOrder(Long id);
}
