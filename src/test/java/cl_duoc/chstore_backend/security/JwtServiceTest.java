package cl_duoc.chstore_backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import cl_duoc.chstore_backend.model.Rol;
import cl_duoc.chstore_backend.model.Usuario;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

@DisplayName("Generación y validación de JWT")
class JwtServiceTest {

    private static final String SECRETO = "clave-de-pruebas-con-mas-de-treinta-y-dos-caracteres";
    private final JwtService jwt = new JwtService(SECRETO, 30, 7);

    private static Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setCorreo("admin@duoc.cl");
        u.setRol(Rol.Administrador);
        return u;
    }

    @Test
    void accessTokenLlevaIdCorreoYRol() {
        var claims = jwt.validar(jwt.generarAccess(usuario()), JwtService.TIPO_ACCESS);
        assertThat(claims.getSubject()).isEqualTo("7");
        assertThat(claims.get("correo", String.class)).isEqualTo("admin@duoc.cl");
        assertThat(claims.get("rol", String.class)).isEqualTo("Administrador");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(30 * 60 * 1000L);
    }

    @Test
    void noSePuedeUsarUnTipoComoOtro() {
        String refresh = jwt.generarRefresh(usuario(), "jti-1", jwt.vencimientoRefresh());
        assertThatThrownBy(() -> jwt.validar(refresh, JwtService.TIPO_ACCESS)).isInstanceOf(JwtException.class);
        String access = jwt.generarAccess(usuario());
        assertThatThrownBy(() -> jwt.validar(access, JwtService.TIPO_REFRESH)).isInstanceOf(JwtException.class);
    }

    @Test
    void rechazaTokenAlteradoOFirmadoConOtraClave() {
        String access = jwt.generarAccess(usuario());
        String alterado = access.substring(0, access.length() - 2) + (access.endsWith("A") ? "BB" : "AA");
        assertThatThrownBy(() -> jwt.validar(alterado, JwtService.TIPO_ACCESS)).isInstanceOf(JwtException.class);

        JwtService otro = new JwtService("otra-clave-distinta-con-mas-de-treinta-y-dos-bytes", 30, 7);
        assertThatThrownBy(() -> jwt.validar(otro.generarAccess(usuario()), JwtService.TIPO_ACCESS)).isInstanceOf(JwtException.class);
    }

    @Test
    void rechazaTokenVencido() {
        String vencido = jwt.generarRefresh(usuario(), "jti-2", Instant.now().minusSeconds(60));
        assertThatThrownBy(() -> jwt.validar(vencido, JwtService.TIPO_REFRESH)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void exigeClaveDeAlMenos32Bytes() {
        assertThatThrownBy(() -> new JwtService("corta", 30, 7)).isInstanceOf(IllegalStateException.class);
    }
}
