package com.plassb.configuracion;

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
                        .title("Servidor PlasSB - API REST (Prototipo 2)")
                        .version("2.0")
                        .description("Servicio externo REST de la planta de reciclaje PlasSB Ltd. con persistencia JPA + H2."));
    }
}
