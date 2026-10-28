package com.xingchen.wms.dto;

import com.xingchen.wms.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class LocationQueryDTO extends PageQuery {
    private String locationCode;
    private String zone;
    private Integer status;
}
