package com.xingchen.wms.common.init;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xingchen.wms.entity.SysUser;
import com.xingchen.wms.entity.WmsWarehouse;
import com.xingchen.wms.mapper.WmsWarehouseMapper;
import com.xingchen.wms.service.SysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 首次启动初始化默认账号（密码统一 123456）与默认仓库
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysUserService sysUserService;
    private final WmsWarehouseMapper warehouseMapper;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initUsers();
        initWarehouse();
    }

    private void initUsers() {
        long count = sysUserService.count(Wrappers.emptyWrapper());
        if (count > 0) {
            return;
        }
        String encoded = passwordEncoder.encode("123456");

        SysUser admin = new SysUser();
        admin.setUsername("admin");
        admin.setPassword(encoded);
        admin.setRealName("系统管理员");
        admin.setRole("ADMIN");
        admin.setStatus(1);

        SysUser keeper = new SysUser();
        keeper.setUsername("keeper");
        keeper.setPassword(encoded);
        keeper.setRealName("仓管员");
        keeper.setRole("KEEPER");
        keeper.setStatus(1);

        sysUserService.saveBatch(List.of(admin, keeper));
        log.info("默认账号初始化完成：admin/123456、keeper/123456");
    }

    private void initWarehouse() {
        Long count = warehouseMapper.selectCount(Wrappers.emptyWrapper());
        if (count != null && count > 0) {
            return;
        }
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setWarehouseCode("WH001");
        warehouse.setWarehouseName("中心仓");
        warehouse.setAddress("默认仓库");
        warehouse.setStatus(1);
        warehouseMapper.insert(warehouse);
        log.info("默认仓库初始化完成：WH001 中心仓");
    }
}
