package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.entity.WmsDock;
import com.smartwms.wms.mapper.WmsDockMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/** 口岸档案只读查询，供收货与发货单据下拉选择。 */
@Service
public class WmsDockService extends ServiceImpl<WmsDockMapper, WmsDock> {

    /** 启用口岸列表；dockType 1收货口 2发货口，传空返回全部 */
    public List<WmsDock> listEnabled(Integer dockType) {
        return list(new LambdaQueryWrapper<WmsDock>()
                .eq(WmsDock::getStatus, 1)
                .and(dockType != null, w -> w.eq(WmsDock::getDockType, dockType).or().eq(WmsDock::getDockType, 3))
                .orderByAsc(WmsDock::getDockCode));
    }
}
