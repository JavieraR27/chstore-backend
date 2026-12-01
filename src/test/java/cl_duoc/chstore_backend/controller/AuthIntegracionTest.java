package cl_duoc.chstore_backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;

import cl_duoc.chstore_backend.PruebaIntegracion;
import cl_duoc.chstore_backend.model.Rol;

@DisplayName("API de autenticación (login, registro, refresh, logout, me)")
class AuthIntegracionTest extends PruebaIntegracion {

    private Map<String, Object> login(String correo, String password) {
        return Map.of("correo", correo, "password", password);
    }

    @Test
    void loginCorrectoEntregaTokensYUsuarioSinPassword() throws Exception {
        enviar("POST", "/auth/login", login(ADMIN, CLAVE), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andExpect(jsonPath("$.refreshToken", not(emptyString())))
                .andExpect(jsonPath("$.expiraEn").value(1800))
                .andExpect(jsonPath("$.usuario.tipoUsuario").value("Administrador"))
                .andExpect(jsonPath("$.usuario.password").doesNotExist())
                .andExpect(jsonPath("$.usuario.passwordHash").doesNotExist());
        assertThat(sesiones.count()).isEqualTo(1);
    }

    @Test
    void elCorreoNoDistingueMayusculas() throws Exception {
        enviar("POST", "/auth/login", login("ADMIN@Duoc.cl", CLAVE), null).andExpect(status().isOk());
    }

    @Test
    void claveIncorrectaYCorreoInexistenteDanElMismoMensaje() throws Exception {
        String mensaje1 = leer(enviar("POST", "/auth/login", login(ADMIN, "mala"), null).andExpect(status().isUnauthorized()))
                .get("mensaje").asText();
        String mensaje2 = leer(enviar("POST", "/auth/login", login("nadie@duoc.cl", "mala"), null).andExpect(status().isUnauthorized()))
                .get("mensaje").asText();
        assertThat(mensaje1).isEqualTo(mensaje2).isEqualTo("Correo o contraseña incorrectos.");
    }

    @Test
    void loginSinDatosResponde400() throws Exception {
        enviar("POST", "/auth/login", Map.of("correo", ""), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.exito").value(false));
    }

    @Test
    void bloqueaElLoginTrasCincoFallos() throws Exception {
        for (int i = 0; i < 5; i++) enviar("POST", "/auth/login", login(ADMIN, "mala"), null).andExpect(status().isUnauthorized());
        enviar("POST", "/auth/login", login(ADMIN, CLAVE), null)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void registroCreaSiempreUnCliente() throws Exception {
        Map<String, Object> datos = new HashMap<>(Map.of("run", "19011029K", "nombre", "Javiera", "apellidos", "Rojas",
                "correo", "Javiera@Gmail.com", "region", "RM", "comuna", "Santiago", "direccion", "Calle 1", "password", "1234"));
        datos.put("tipoUsuario", "Administrador");
        enviar("POST", "/auth/registro", datos, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.tipoUsuario").value("Cliente"))
                .andExpect(jsonPath("$.usuario.correo").value("javiera@gmail.com"));
        assertThat(usuarios.findByRunIgnoreCase("19011029K").orElseThrow().getRol()).isEqualTo(Rol.Cliente);
        // La contraseña se guarda como hash BCrypt
        assertThat(usuarios.findByRunIgnoreCase("19011029K").orElseThrow().getPasswordHash()).startsWith("$2a$");
        enviar("POST", "/auth/login", login("javiera@gmail.com", "1234"), null).andExpect(status().isOk());
    }

    @Test
    void registroRechazaCorreoRepetidoYDatosInvalidos() throws Exception {
        Map<String, Object> base = Map.of("run", "19011029K", "nombre", "A", "apellidos", "B", "correo", CLIENTE,
                "region", "RM", "comuna", "Santiago", "direccion", "x", "password", "1234");
        enviar("POST", "/auth/registro", base, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.campo").value("correo"));

        Map<String, Object> correoMalo = new HashMap<>(base);
        correoMalo.put("correo", "a@hotmail.com");
        enviar("POST", "/auth/registro", correoMalo, null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("correo"));

        Map<String, Object> claveCorta = new HashMap<>(base);
        claveCorta.put("correo", "nuevo@gmail.com");
        claveCorta.put("password", "12");
        enviar("POST", "/auth/registro", claveCorta, null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("password"));
    }

    @Test
    void meDevuelveLaCuentaDelToken() throws Exception {
        enviar("GET", "/auth/me", null, VENDEDOR)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.correo").value(VENDEDOR))
                .andExpect(jsonPath("$.usuario.tipoUsuario").value("Vendedor"));
    }

    @Test
    void sinTokenOConTokenInvalidoResponde401() throws Exception {
        mvc.perform(get(API + "/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes iniciar sesión."));
        mvc.perform(get(API + "/auth/me").header("Authorization", "Bearer basura")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("El token de sesión no es válido."));
    }

    @Test
    void elRefreshTokenNoSirveComoAccessToken() throws Exception {
        String refresh = sesion(ADMIN).get("refreshToken").asText();
        mvc.perform(get(API + "/auth/me").header("Authorization", "Bearer " + refresh)).andExpect(status().isUnauthorized());
    }

    @Test
    void renovarEntregaUnParNuevoYElAnteriorDejaDeServir() throws Exception {
        String refresh = sesion(CLIENTE).get("refreshToken").asText();
        JsonNode nueva = leer(enviar("POST", "/auth/refresh", Map.of("refreshToken", refresh), null).andExpect(status().isOk()));
        assertThat(nueva.get("refreshToken").asText()).isNotEqualTo(refresh);
        mvc.perform(get(API + "/auth/me").header("Authorization", "Bearer " + nueva.get("token").asText()))
                .andExpect(status().isOk());

        // Reusar el refresh ya canjeado es sospechoso: se rechaza y se cierran todas las sesiones de la cuenta
        enviar("POST", "/auth/refresh", Map.of("refreshToken", refresh), null).andExpect(status().isUnauthorized());
        enviar("POST", "/auth/refresh", Map.of("refreshToken", nueva.get("refreshToken").asText()), null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutInvalidaElRefreshToken() throws Exception {
        JsonNode sesion = sesion(CLIENTE);
        String refresh = sesion.get("refreshToken").asText();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(API + "/auth/logout")
                .header("Authorization", "Bearer " + sesion.get("token").asText())
                .contentType("application/json").content(cuerpo(Map.of("refreshToken", refresh))))
                .andExpect(status().isNoContent());
        enviar("POST", "/auth/refresh", Map.of("refreshToken", refresh), null).andExpect(status().isUnauthorized());
    }

    @Test
    void unaCuentaEliminadaPierdeElAccesoDeInmediato() throws Exception {
        String tokenCliente = token(CLIENTE);
        enviar("DELETE", "/usuarios/333333333", null, ADMIN).andExpect(status().isNoContent());
        mvc.perform(get(API + "/auth/me").header("Authorization", "Bearer " + tokenCliente)).andExpect(status().isUnauthorized());
    }

    @Test
    void unCambioDePerfilSeAplicaSinVolverAIniciarSesion() throws Exception {
        String tokenVendedor = token(VENDEDOR);
        mvc.perform(get(API + "/usuarios").header("Authorization", "Bearer " + tokenVendedor)).andExpect(status().isForbidden());
        enviar("PUT", "/usuarios/222222222", Map.of("tipoUsuario", "Administrador"), ADMIN).andExpect(status().isOk());
        mvc.perform(get(API + "/usuarios").header("Authorization", "Bearer " + tokenVendedor)).andExpect(status().isOk());
    }
}
