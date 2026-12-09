package com.smartwms.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 站内通知消息 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notification")
public class SysNotification extends BaseEntity {
    /** alarm / system */
    private String type;
    /** 1 提示 2 警告 3 严重 */
    private Integer level;
    private String title;
    private String content;
    /** 0 未读 1 已读 */
    private Integer isRead;
    /** 关联业务标识，如告警记录ID */
    private String bizKey;
}
