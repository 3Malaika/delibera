package cm.sji.delibera.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI deliberaOpenApi() {
        String scheme = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Delibera — API de configuration")
                        .version("v1")
                        .description("""
                                Contrat REST unique consommé par le poste Web/desktop et, plus tard,
                                l'application mobile Flutter. Le serveur est la seule autorité pour
                                les rôles, les permissions, l'établissement et l'état des objets.
                                """)
                        .contact(new Contact().name("Équipe Delibera — SJI / SJM"))
                        .license(new License().name("Usage académique interne")))
                .components(new Components().addSecuritySchemes(scheme,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Jeton émis par POST /api/v1/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(scheme));
    }
}
