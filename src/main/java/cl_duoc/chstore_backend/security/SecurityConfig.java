package cl_duoc.chstore_backend.security;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Seguridad de la API.
 * - Sin estado (STATELESS): no hay sesión en el servidor; cada petición se
 *   identifica con su JWT. Por eso CSRF no aplica y se desactiva.
 * - Matriz de permisos por perfil (Anexo 1):
 *   Administrador: todo. Vendedor: ver productos y órdenes. Cliente: tienda,
 *   su cuenta y sus compras. Invitado: catálogo, registro, login y comprar.
 * - Las reglas finas (por ejemplo, "solo tu propia cuenta") se revisan en los servicios.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ADMIN = "Administrador";
    private static final String VENDEDOR = "Vendedor";
    private static final String API = "/api/v1";

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtAuthFilter jwtFiltro,
            RespuestasSeguridad respuestas) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(e -> e.authenticationEntryPoint(respuestas).accessDeniedHandler(respuestas))
                .authorizeHttpRequests(auth -> auth
                        // Documentación y errores
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()

                        // Autenticación
                        .requestMatchers(POST, API + "/auth/login", API + "/auth/registro", API + "/auth/refresh").permitAll()
                        .requestMatchers(API + "/auth/**").authenticated()
                        .requestMatchers(GET, API + "/salud").permitAll()

                        // Catálogo: lectura pública, cambios solo Administrador
                        .requestMatchers(GET, API + "/productos/**", API + "/categorias/**").permitAll()
                        .requestMatchers(POST, API + "/productos/**", API + "/categorias/**").hasRole(ADMIN)
                        .requestMatchers(PUT, API + "/productos/**", API + "/categorias/**").hasRole(ADMIN)
                        .requestMatchers(DELETE, API + "/productos/**", API + "/categorias/**").hasRole(ADMIN)

                        // Usuarios: gestión del Administrador; cada uno puede ver y editar su cuenta (lo revisa UsuarioService)
                        .requestMatchers(GET, API + "/usuarios").hasRole(ADMIN)
                        .requestMatchers(GET, API + "/usuarios/*").authenticated()
                        .requestMatchers(PUT, API + "/usuarios/*").authenticated()
                        .requestMatchers(API + "/usuarios/**").hasRole(ADMIN)

                        // Boletas: cualquiera compra; el personal ve; solo el Administrador modifica o elimina
                        .requestMatchers(POST, API + "/boletas").permitAll()
                        .requestMatchers(GET, API + "/boletas/mias").authenticated()
                        .requestMatchers(GET, API + "/boletas").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers(GET, API + "/boletas/*").authenticated()
                        .requestMatchers(API + "/boletas/**").hasRole(ADMIN)

                        .anyRequest().denyAll())
                .addFilterBefore(jwtFiltro, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * El filtro JWT es un @Component; sin esto Spring Boot también lo registraría como
     * filtro del servidor y correría fuera de la cadena de seguridad.
     */
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> noRegistrarFiltroJwtDosVeces(JwtAuthFilter filtro) {
        FilterRegistrationBean<JwtAuthFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }
}
