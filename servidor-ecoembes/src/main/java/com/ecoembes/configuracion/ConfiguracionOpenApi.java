package com.ecoembes.configuracion;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionOpenApi {

    @Bean
    public OpenAPI configurarOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Servidor Ecoembes - API REST (Prototipo 2)")
                        .version("2.0")
                        .description("API REST del Servidor Ecoembes con persistencia JPA + H2 e integración con las plantas externas PlasSB (REST) y ContSocket (TCP Socket)."));
    }
}
