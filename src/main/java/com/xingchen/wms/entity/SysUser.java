package com.xingchen.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xingchen.wms.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统用户
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /** 登录账号 */
    private String username;

    /** BCrypt 密码，默认查询不返回 */
    @TableField(select = false)
    private String password;

    /** 姓名 */
    private String realName;

    /** 角色：ADMIN-管理员 KEEPER-仓管员 */
    private String role;

    /** 状态：1-启用 0-停用 */
    private Integer status;
}
