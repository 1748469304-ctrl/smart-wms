package com.xingchen.wms.vo;

import lombok.Data;

@Data
public class UserInfoVO {
    private Long id;
    private String username;
    private String realName;
    private String role;
    private Integer status;
}
