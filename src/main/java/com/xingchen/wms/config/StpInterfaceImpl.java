package com.xingchen.wms.config;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import com.xingchen.wms.vo.UserInfoVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sa-Token 角色来源：登录时会把 UserInfoVO 存入会话，
 * 这里从会话中读取用户角色，使 @SaCheckRole 注解与 StpUtil.hasRole 生效。
 */
@Component
public class StpInterfaceImpl implements StpInterface {

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return new ArrayList<>();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        SaSession session = StpUtil.getSessionByLoginId(loginId, false);
        if (session == null) {
            return new ArrayList<>();
        }
        Object obj = session.get("loginUser");
        if (obj instanceof UserInfoVO vo && vo.getRole() != null) {
            return Collections.singletonList(vo.getRole());
        }
        return new ArrayList<>();
    }
}
