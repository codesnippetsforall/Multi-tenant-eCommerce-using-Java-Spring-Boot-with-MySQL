package com.fxcom.logistics.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {
    
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Multi-tenant Commerce Ingestion API")
                .version("1.0.0")
                .description("CRUD + search APIs for Organizations, Websites, Orders, Fulfillments, and Tracking. " +
                    "Supports date-time range filtering and pagination (page/size).")
                .contact(new Contact()
                    .name("Fenix Commerce")
                    .email("support@fxcom.com"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("https://www.apache.org/licenses/LICENSE-2.0.html")))
            .servers(List.of(
                new Server().url("http://localhost:8080").description("Local Development Server"),
                new Server().url("https://api.example.com").description("Production Server")
            ));
    }
}
