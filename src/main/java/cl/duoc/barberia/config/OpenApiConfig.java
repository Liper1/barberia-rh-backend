package cl.duoc.barberia.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacion Swagger en /swagger-ui.html.
 * Define el esquema "bearerAuth": con el boton Authorize se pega el accessToken
 * del login y Swagger lo envia en cada peticion.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI documentacion() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Barbería RH")
                        .version("v1")
                        .description("API REST de la tienda Barbería RH (DSY1104 Desarrollo Fullstack II, Evaluación Parcial 3). "
                                + "Para probar rutas protegidas: haz login en POST /api/v1/auth/login, copia el accessToken "
                                + "y pégalo en el botón Authorize.")
                        .contact(new Contact().name("Felipe Riquelme Montt")))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token obtenido en /api/v1/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
