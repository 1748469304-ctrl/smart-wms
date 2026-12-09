package com.smartwms.wms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.smartwms.wms.mapper")
@EnableScheduling
public class WmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(WmsApplication.class, args);
        System.out.println("""

                ====================================================
                  智能仓储管理系统 后端启动成功  http://localhost:8080/api
                  接口文档: http://localhost:8080/api/doc.html
                ====================================================
                """);
    }
}
