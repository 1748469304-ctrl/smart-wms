package com.smartwms.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwms.wms.entity.SysNotification;
import org.apache.ibatis.annotations.Mapper;

/** 站内通知消息 */
@Mapper
public interface SysNotificationMapper extends BaseMapper<SysNotification> {
}
