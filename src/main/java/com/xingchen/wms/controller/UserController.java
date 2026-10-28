package com.xingchen.wms.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.xingchen.wms.common.page.PageQuery;
import com.xingchen.wms.common.result.R;
import com.xingchen.wms.dto.UserCreateDTO;
import com.xingchen.wms.entity.SysUser;
import com.xingchen.wms.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户管理（仅管理员）")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@SaCheckRole("ADMIN")
public class UserController {

    private final SysUserService sysUserService;

    @Operation(summary = "分页查询用户")
    @GetMapping("/page")
    public R<IPage<SysUser>> page(PageQuery query,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) String role) {
        return R.ok(sysUserService.pageUsers(query, keyword, role));
    }

    @Operation(summary = "新增用户")
    @PostMapping
    public R<Void> create(@Valid @RequestBody UserCreateDTO dto) {
        sysUserService.createUser(dto);
        return R.ok();
    }

    @Operation(summary = "启用/停用用户")
    @PutMapping("/{id}/status/{status}")
    public R<Void> changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        sysUserService.changeUserStatus(id, status);
        return R.ok();
    }
}
