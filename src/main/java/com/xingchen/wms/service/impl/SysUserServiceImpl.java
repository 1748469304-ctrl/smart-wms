package com.xingchen.wms.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xingchen.wms.common.exception.BizException;
import com.xingchen.wms.common.page.PageQuery;
import com.xingchen.wms.dto.LoginDTO;
import com.xingchen.wms.dto.UserCreateDTO;
import com.xingchen.wms.entity.SysUser;
import com.xingchen.wms.mapper.SysUserMapper;
import com.xingchen.wms.service.SysUserService;
import com.xingchen.wms.vo.LoginVO;
import com.xingchen.wms.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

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

    @Override
    public IPage<SysUser> pageUsers(PageQuery query, String keyword, String role) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(SysUser::getRole, role);
        }
        wrapper.orderByDesc(SysUser::getCreateTime);
        return page(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
    }

    @Override
    public void createUser(UserCreateDTO dto) {
        if (baseMapper.selectByUsername(dto.getUsername()) != null) {
            throw new BizException("登录账号已存在：" + dto.getUsername());
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setRealName(dto.getRealName());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(dto.getRole());
        user.setStatus(dto.getStatus());
        save(user);
    }

    @Override
    public void changeUserStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态值非法，只允许 0(停用) 或 1(启用)");
        }
        SysUser user = getById(id);
        if (user == null) {
            throw new BizException("用户不存在，无法修改");
        }
        if (id == StpUtil.getLoginIdAsLong() && status == 0) {
            throw new BizException("不能停用当前登录账号");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        updateById(update);
    }

    private UserInfoVO toVO(SysUser user) {
        UserInfoVO vo = new UserInfoVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }
}
