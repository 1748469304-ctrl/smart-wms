package com.xingchen.wms.dto;

import com.xingchen.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class OutboundQueryDTO extends PageQuery {
    private String orderNo;
    private Integer status;
}
