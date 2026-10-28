package com.xingchen.wms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.xingchen.wms.mapper")
public class WmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(WmsApplication.class, args);
        System.out.println("""

                ====================================================
                  AI星辰WMS 后端启动成功  http://localhost:8080/api
                  接口文档: http://localhost:8080/api/doc.html
                ====================================================
                """);
    }
}
