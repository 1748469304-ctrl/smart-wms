package com.smartwms.wms.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartwms.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/**
 * 打印记录
 */
@Data
@TableName("sys_print_log")
public class SysPrintLog extends BaseEntity {

    /** 打印记录表只有 id / create_time 及业务列，以下公共字段不落库 */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private Integer delFlag;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private LocalDateTime updateTime;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String createBy;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String updateBy;
    /** INBOUND/OUTBOUND/WAVE/SKU_LABEL/LOCATION_LABEL */
    private String bizType;

    /** 业务单号 */
    private String bizNo;

    /** 模板 */
    private String template;

    /** 操作人 */
    private String operator;

}
