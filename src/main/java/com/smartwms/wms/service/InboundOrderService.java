package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwms.wms.dto.InboundOrderDTO;
import com.smartwms.wms.dto.InboundQueryDTO;
import com.smartwms.wms.entity.WmsInboundOrder;
import com.smartwms.wms.vo.InboundOrderVO;

public interface InboundOrderService extends IService<WmsInboundOrder> {

    IPage<WmsInboundOrder> pageQuery(InboundQueryDTO query);

    InboundOrderVO getDetail(Long id);

    Long createOrder(InboundOrderDTO dto);

    /** 收货上架：写库存、记流水、翻转单据状态，单事务 */
    void receive(Long id);

    /** 仅收货：商品进入收货暂存库位 STAGE-IN，单据由「待收货」转为「已收货待上架」 */
    void receiveToStaging(Long id);

    /** 上架：把暂存区商品移入目标库位；未收货的单据会先自动收货，全部明细上架完成后单据完成 */
    void putAway(Long id, com.smartwms.wms.dto.PutAwayDTO dto);

    void cancel(Long id);

    void deleteOrder(Long id);
}
