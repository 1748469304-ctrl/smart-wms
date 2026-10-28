package com.xingchen.wms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xingchen.wms.dto.LoginDTO;
import com.xingchen.wms.entity.SysUser;
import com.xingchen.wms.vo.LoginVO;
import com.xingchen.wms.vo.UserInfoVO;

public interface SysUserService extends IService<SysUser> {

    LoginVO login(LoginDTO dto);

    UserInfoVO currentUserInfo();

    void logout();
}
