package br.com.marea.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuração da documentação OpenAPI exposta pelo Swagger UI.
 *
 * <p>Swagger UI: {@code /swagger-ui.html}<br>
 * JSON OpenAPI: {@code /v3/api-docs}</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mareaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Marea API")
                        .description("""
                                API REST do e-commerce Marea.

                                Recursos disponíveis: usuários, endereços, categorias,
                                produtos e pedidos.
                                """)
                        .version("v1")
                        .contact(new Contact()
                                .name("Marea")
                                .email("contato@marea.com.br"))
                        .license(new License().name("Uso interno")))
                .servers(List.of(
                        new Server().url("/").description("Servidor atual")))
                // Esquema documentado para quando a autenticação JWT for implementada.
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT (ainda não aplicado nas rotas)")));
    }
}
