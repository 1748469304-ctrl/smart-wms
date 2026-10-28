package com.xingchen.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xingchen.wms.dto.OutboundOrderDTO;
import com.xingchen.wms.dto.OutboundQueryDTO;
import com.xingchen.wms.entity.WmsOutboundOrder;
import com.xingchen.wms.vo.OutboundOrderVO;

public interface OutboundOrderService extends IService<WmsOutboundOrder> {

    IPage<WmsOutboundOrder> pageQuery(OutboundQueryDTO query);

    OutboundOrderVO getDetail(Long id);

    Long createOrder(OutboundOrderDTO dto);

    /** 拣货发货：条件扣减防超卖、记流水、翻转状态，单事务 */
    void ship(Long id);

    void cancel(Long id);

    void deleteOrder(Long id);
}
