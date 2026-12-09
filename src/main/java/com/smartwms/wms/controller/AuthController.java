package com.smartwms.wms.controller;

import com.smartwms.wms.common.result.R;
import com.smartwms.wms.dto.LoginDTO;
import com.smartwms.wms.service.SysUserService;
import com.smartwms.wms.vo.LoginVO;
import com.smartwms.wms.vo.UserInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "登录鉴权")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserService sysUserService;

    @Operation(summary = "账号密码登录")
    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(sysUserService.login(dto));
    }

    @Operation(summary = "获取当前登录用户")
    @GetMapping("/info")
    public R<UserInfoVO> info() {
        return R.ok(sysUserService.currentUserInfo());
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public R<Void> logout() {
        sysUserService.logout();
        return R.ok();
    }
}
