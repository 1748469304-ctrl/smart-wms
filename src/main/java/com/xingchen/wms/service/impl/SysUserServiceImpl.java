package com.xingchen.wms.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.dto.LoginDTO;
import com.xingchen.wms.entity.SysUser;
import com.xingchen.wms.mapper.SysUserMapper;
import com.xingchen.wms.service.SysUserService;
import com.xingchen.wms.vo.LoginVO;
import com.xingchen.wms.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser user = baseMapper.selectByUsername(dto.getUsername());
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("账号已停用，请联系管理员");
        }
        StpUtil.login(user.getId());
        StpUtil.getSession().set("loginUser", toVO(user));

        LoginVO vo = new LoginVO();
        vo.setToken(StpUtil.getTokenValue());
        vo.setUserInfo(toVO(user));
        return vo;
    }

    @Override
    public UserInfoVO currentUserInfo() {
        long userId = StpUtil.getLoginIdAsLong();
        SysUser user = getById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在或已失效");
        }
        return toVO(user);
    }

    @Override
    public void logout() {
        StpUtil.logout();
    }

    private UserInfoVO toVO(SysUser user) {
        UserInfoVO vo = new UserInfoVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }
}
