package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwms.wms.entity.WmsOwner;
import com.smartwms.wms.mapper.WmsOwnerMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/** 货主档案只读查询，供商品与单据下拉选择。 */
@Service
public class WmsOwnerService extends ServiceImpl<WmsOwnerMapper, WmsOwner> {

    public List<WmsOwner> listEnabled() {
        return list(new LambdaQueryWrapper<WmsOwner>()
                .eq(WmsOwner::getStatus, 1).orderByAsc(WmsOwner::getOwnerCode));
    }
}
