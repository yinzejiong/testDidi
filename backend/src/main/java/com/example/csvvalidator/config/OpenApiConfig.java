package com.example.csvvalidator.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI csvValidatorOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("CSV 数据校验台 API")
                .version("1.0.0")
                .description("CSV 上传校验、历史查询与结果下载接口"));
    }
}
