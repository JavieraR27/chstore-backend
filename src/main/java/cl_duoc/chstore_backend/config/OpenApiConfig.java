package cl_duoc.chstore_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

/**
 * Documentación OpenAPI que muestra Swagger UI en /swagger-ui.html.
 * Define el esquema "bearerAuth": en Swagger se inicia sesión con POST /auth/login,
 * se copia el token y se pega en el botón "Authorize" para probar las rutas protegidas.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ch.Store API")
                        .version("v1")
                        .description("""
                                API REST de la tienda online Ch.Store (DSY1104 - Evaluación Parcial 3).

                                **Perfiles:** Administrador (acceso total), Vendedor (ve productos y órdenes) y Cliente (tienda).

                                **Cómo probar las rutas protegidas:**
                                1. Ejecuta `POST /api/v1/auth/login` con una cuenta demo (por ejemplo `admin@duoc.cl` / `demo1234`).
                                2. Copia el valor de `token` de la respuesta.
                                3. Presiona **Authorize** y pégalo.

                                Respuestas de error: `{ "exito": false, "mensaje": "...", "campo": "..." }`.
                                401 = falta iniciar sesión o el token venció; 403 = el perfil no tiene permiso.""")
                        .contact(new Contact().name("Equipo Ch.Store")))
                .addServersItem(new Server().url("/").description("Servidor actual"))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token obtenido en /api/v1/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}
