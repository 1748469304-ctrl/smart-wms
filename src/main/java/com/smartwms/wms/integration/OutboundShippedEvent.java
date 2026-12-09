package com.smartwms.wms.integration;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/** 出库单已发货事件：事务提交后由物流适配器补运单号并回调 OMS */
@Getter
public class OutboundShippedEvent extends ApplicationEvent {

    private final Long outboundId;
    private final String orderNo;

    public OutboundShippedEvent(Object source, Long outboundId, String orderNo) {
        super(source);
        this.outboundId = outboundId;
        this.orderNo = orderNo;
    }
}
