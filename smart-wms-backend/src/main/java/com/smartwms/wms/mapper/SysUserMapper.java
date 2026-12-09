package com.smartwms.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwms.wms.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 登录专用查询：携带密码字段
     */
    @Select("SELECT id, username, password, real_name, role, status, create_time, update_time, create_by, update_by, del_flag "
            + "FROM sys_user WHERE username = #{username} AND del_flag = 0 LIMIT 1")
    SysUser selectByUsername(@Param("username") String username);
}
