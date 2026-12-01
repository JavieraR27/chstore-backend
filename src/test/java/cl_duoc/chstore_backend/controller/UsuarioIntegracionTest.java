package cl_duoc.chstore_backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import cl_duoc.chstore_backend.PruebaIntegracion;
import cl_duoc.chstore_backend.model.Rol;

@DisplayName("Gestión de usuarios")
class UsuarioIntegracionTest extends PruebaIntegracion {

    private Map<String, Object> usuarioNuevo() {
        return new HashMap<>(Map.of("run", "19011029K", "nombre", "Mhyjal", "apellidos", "Rozas",
                "correo", "mhyjal@duoc.cl", "tipoUsuario", "Vendedor", "region", "RM", "comuna", "Santiago",
                "direccion", "Calle 2", "password", "clave1"));
    }

    @Test
    void elAdministradorCreaUnaCuentaConPerfil() throws Exception {
        enviar("POST", "/usuarios", usuarioNuevo(), ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoUsuario").value("Vendedor"))
                .andExpect(jsonPath("$.password").doesNotExist());
        enviar("POST", "/auth/login", Map.of("correo", "mhyjal@duoc.cl", "password", "clave1"), null)
                .andExpect(status().isOk());
    }

    @Test
    void validaRunPerfilYDuplicados() throws Exception {
        Map<String, Object> runMalo = usuarioNuevo();
        runMalo.put("run", "19011029-K");
        enviar("POST", "/usuarios", runMalo, ADMIN).andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("run"));

        Map<String, Object> perfilMalo = usuarioNuevo();
        perfilMalo.put("tipoUsuario", "Jefe");
        enviar("POST", "/usuarios", perfilMalo, ADMIN).andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("tipoUsuario"));

        Map<String, Object> runRepetido = usuarioNuevo();
        runRepetido.put("run", "111111111");
        enviar("POST", "/usuarios", runRepetido, ADMIN).andExpect(status().isConflict()).andExpect(jsonPath("$.campo").value("run"));

        Map<String, Object> sinClave = usuarioNuevo();
        sinClave.remove("password");
        enviar("POST", "/usuarios", sinClave, ADMIN).andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("password"));
    }

    @Test
    void unClienteEditaSusDatosPeroNoSuPerfilNiSuCorreo() throws Exception {
        enviar("PUT", "/usuarios/333333333",
                Map.of("direccion", "Nueva 456", "tipoUsuario", "Administrador", "correo", "otro.correo@gmail.com"), CLIENTE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Nueva 456"))
                .andExpect(jsonPath("$.tipoUsuario").value("Cliente"))
                .andExpect(jsonPath("$.correo").value(CLIENTE));
    }

    @Test
    void elAdministradorPuedeCambiarPerfilYContrasena() throws Exception {
        String refreshAnterior = sesion(CLIENTE).get("refreshToken").asText();
        enviar("PUT", "/usuarios/333333333", Map.of("tipoUsuario", "Vendedor", "password", "nueva123"), ADMIN)
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipoUsuario").value("Vendedor"));
        assertThat(usuarios.findByRunIgnoreCase("333333333").orElseThrow().getRol()).isEqualTo(Rol.Vendedor);
        // Cambiar la clave cierra las sesiones abiertas
        enviar("POST", "/auth/refresh", Map.of("refreshToken", refreshAnterior), null).andExpect(status().isUnauthorized());
        enviar("POST", "/auth/login", Map.of("correo", CLIENTE, "password", "nueva123"), null).andExpect(status().isOk());
    }

    @Test
    void elAdministradorNoPuedeEliminarSuPropiaCuenta() throws Exception {
        enviar("DELETE", "/usuarios/111111111", null, ADMIN).andExpect(status().isConflict());
        assertThat(usuarios.existsByRunIgnoreCase("111111111")).isTrue();
    }

    @Test
    void eliminarUnUsuarioConservaSusCompras() throws Exception {
        enviar("POST", "/boletas", Map.of("cliente", "Cliente", "estado", "Pendiente de despacho",
                "items", java.util.List.of(Map.of("codigo", "VES-001", "cantidad", 1))), CLIENTE).andExpect(status().isCreated());
        long antes = boletas.count();
        enviar("DELETE", "/usuarios/333333333", null, ADMIN).andExpect(status().isNoContent());
        assertThat(boletas.count()).isEqualTo(antes);
    }

    @Test
    void usuarioInexistenteResponde404() throws Exception {
        enviar("GET", "/usuarios/999999999", null, ADMIN).andExpect(status().isNotFound());
    }
}
