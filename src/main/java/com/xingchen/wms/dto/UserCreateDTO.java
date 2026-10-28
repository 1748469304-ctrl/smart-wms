package com.xingchen.wms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增用户请求
 */
@Data
public class UserCreateDTO {

    @NotBlank(message = "登录账号不能为空")
    @Size(max = 30, message = "登录账号最长 30 个字符")
    private String username;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 30, message = "姓名最长 30 个字符")
    private String realName;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度须为 6-32 位")
    private String password;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "ADMIN|KEEPER", message = "角色只能为 ADMIN（管理员）或 KEEPER（仓管员）")
    private String role;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为 0（停用）或 1（启用）")
    @Max(value = 1, message = "状态只能为 0（停用）或 1（启用）")
    private Integer status;
}
