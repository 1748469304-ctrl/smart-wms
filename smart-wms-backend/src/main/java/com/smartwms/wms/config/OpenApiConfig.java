package com.smartwms.wms.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档配置
 */
@Configuration
public class OpenApiConfig {

    private static final String TOKEN_HEADER = "Authorization";

    @Bean
    public OpenAPI wmsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("智能仓储管理系统 接口文档")
                        .description("智能仓储管理系统后端接口")
                        .version("1.0.0"))
                .schemaRequirement(TOKEN_HEADER, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name(TOKEN_HEADER))
                .addSecurityItem(new SecurityRequirement().addList(TOKEN_HEADER));
    }
}
