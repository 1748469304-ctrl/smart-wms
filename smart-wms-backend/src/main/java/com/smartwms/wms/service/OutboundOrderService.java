package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwms.wms.dto.OutboundOrderDTO;
import com.smartwms.wms.dto.OutboundQueryDTO;
import com.smartwms.wms.entity.WmsOutboundOrder;
import com.smartwms.wms.vo.OutboundOrderVO;

public interface OutboundOrderService extends IService<WmsOutboundOrder> {

    IPage<WmsOutboundOrder> pageQuery(OutboundQueryDTO query);

    OutboundOrderVO getDetail(Long id);

    Long createOrder(OutboundOrderDTO dto);

    /** 快速拣货发货（未走波次）：条件扣减防超卖、记流水、翻转状态，单事务；已打包的单据只做发货确认 */
    void ship(Long id);

    /** 打包：记录包裹与承运商，出库单由「待打包」进入「待发货」 */
    void pack(Long id, com.smartwms.wms.dto.PackageDTO dto);

    void cancel(Long id);

    void deleteOrder(Long id);
}
