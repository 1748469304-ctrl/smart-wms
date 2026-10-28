package com.xingchen.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xingchen.wms.common.page.PageQuery;
import com.xingchen.wms.dto.LoginDTO;
import com.xingchen.wms.dto.UserCreateDTO;
import com.xingchen.wms.entity.SysUser;
import com.xingchen.wms.vo.LoginVO;
import com.xingchen.wms.vo.UserInfoVO;

public interface SysUserService extends IService<SysUser> {

    LoginVO login(LoginDTO dto);

    UserInfoVO currentUserInfo();

    void logout();

    /** 分页查询用户（仅管理员） */
    IPage<SysUser> pageUsers(PageQuery query, String keyword, String role);

    /** 新增用户（仅管理员） */
    void createUser(UserCreateDTO dto);

    /** 启用/停用用户（仅管理员，不能停用自己） */
    void changeUserStatus(Long id, Integer status);
}
