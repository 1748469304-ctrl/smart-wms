package com.smartwms.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwms.wms.entity.WmsPackage;
import org.apache.ibatis.annotations.Mapper;

/**
 * WmsPackage 表数据访问
 */
@Mapper
public interface WmsPackageMapper extends BaseMapper<WmsPackage> {
}
