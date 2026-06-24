package com.example.game_server_commander.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gameServerCommanderOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Game Server Commander API")
                        .description("API REST para gerenciar a execução e comandos de um servidor de jogo via RCON")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Suporte")
                                .email("suporte@example.com")));
    }
}
