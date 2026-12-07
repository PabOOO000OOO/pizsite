package com.example.shop.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

/** Одинаковая OpenAPI-документация для каждого сервиса: заголовок, JWT-схема, адрес через шлюз. */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(OpenAPI.class)
public class OpenApiAutoConfiguration {

    @Bean
    public OpenAPI serviceOpenApi(@Value("${spring.application.name}") String name) {
        // CurrentUser подставляется из заголовков шлюза - в Swagger его показывать не нужно
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(CurrentUser.class);
        return new OpenAPI()
                .info(new Info().title(name + " API").version("1.0.0")
                        .description("REST API микросервиса " + name + ". Авторизация: Bearer JWT, "
                                + "токен выдаёт POST /api/auth/login."))
                // запросы из Swagger UI идут на тот же хост, где открыт UI (то есть через API Gateway)
                .servers(List.of(new Server().url("/")))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
