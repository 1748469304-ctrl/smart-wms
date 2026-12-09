package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwms.wms.common.page.PageQuery;
import com.smartwms.wms.dto.LoginDTO;
import com.smartwms.wms.dto.UserCreateDTO;
import com.smartwms.wms.entity.SysUser;
import com.smartwms.wms.vo.LoginVO;
import com.smartwms.wms.vo.UserInfoVO;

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
