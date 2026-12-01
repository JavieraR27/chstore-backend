package cl_duoc.chstore_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import cl_duoc.chstore_backend.exception.ErrorNegocio;

@DisplayName("Validaciones (RUN, correo, contraseña)")
class ValidacionesTest {

    @ParameterizedTest
    @ValueSource(strings = {"19011029K", "19011029k", "111111111", "7654321-6"})
    void runValidoONormaliza(String run) {
        if (run.contains("-")) {
            assertThatThrownBy(() -> Validaciones.run(run)).isInstanceOf(ErrorNegocio.class).hasMessageContaining("sin puntos ni guion");
        } else {
            assertThat(Validaciones.run(run)).isEqualTo(run.toUpperCase());
        }
    }

    @Test
    void digitoVerificadorModulo11() {
        assertThat(Validaciones.digitoVerificador("19011029")).isEqualTo('K');
        assertThat(Validaciones.digitoVerificador("11111111")).isEqualTo('1');
        assertThat(Validaciones.digitoVerificador("12345678")).isEqualTo('5');
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456789", "12345", "1234567890", "12A45678K"})
    void runInvalido(String run) {
        assertThatThrownBy(() -> Validaciones.run(run))
                .isInstanceOfSatisfying(ErrorNegocio.class, e -> assertThat(e.getCampo()).isEqualTo("run"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@duoc.cl", "PROFE@profesor.duoc.cl", "x@gmail.com"})
    void correoDeDominioPermitido(String correo) {
        assertThat(Validaciones.correo(correo)).isEqualTo(correo.toLowerCase());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@hotmail.com", "sin-arroba", "a b@gmail.com", ""})
    void correoRechazado(String correo) {
        assertThatThrownBy(() -> Validaciones.correo(correo))
                .isInstanceOfSatisfying(ErrorNegocio.class, e -> assertThat(e.getCampo()).isEqualTo("correo"));
    }

    @Test
    void passwordEntre4y64() {
        assertThat(Validaciones.password("1234")).isEqualTo("1234");
        assertThatThrownBy(() -> Validaciones.password("123")).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> Validaciones.password("x".repeat(65))).isInstanceOf(ErrorNegocio.class);
        assertThatThrownBy(() -> Validaciones.password(null)).isInstanceOf(ErrorNegocio.class);
    }

    @Test
    void cuponesVigentes() {
        assertThat(Cupones.porcentaje("chstore10")).contains(10);
        assertThat(Cupones.porcentaje(" DUOC15 ")).contains(15);
        assertThat(Cupones.porcentaje("FALSO")).isEmpty();
    }
}
