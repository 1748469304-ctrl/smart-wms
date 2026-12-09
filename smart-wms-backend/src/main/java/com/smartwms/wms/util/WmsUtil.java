package com.smartwms.wms.util;

import cn.dev33.satoken.stp.StpUtil;
import com.smartwms.wms.entity.SysUser;
import com.smartwms.wms.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 仓储通用工具：业务单号生成、当前操作员。
 */
@Component
@RequiredArgsConstructor
public class WmsUtil {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SysUserMapper sysUserMapper;

    /** 生成业务单号：前缀 + 时间戳(秒) + 3 位随机数 */
    public String genNo(String prefix) {
        return prefix + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(100, 1000);
    }

    /** 当前登录操作员账号，未登录场景返回 system */
    public String operator() {
        try {
            if (!StpUtil.isLogin()) {
                return "system";
            }
            SysUser u = sysUserMapper.selectById(StpUtil.getLoginIdAsLong());
            return u != null ? u.getUsername() : "system";
        } catch (Exception e) {
            return "system";
        }
    }
}
