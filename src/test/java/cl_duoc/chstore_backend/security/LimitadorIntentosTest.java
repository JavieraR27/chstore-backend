package cl_duoc.chstore_backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Límite de intentos de login")
class LimitadorIntentosTest {

    /** Reloj que se puede adelantar a mano. */
    static class RelojManual extends Clock {
        Instant ahora = Instant.parse("2026-11-30T12:00:00Z");

        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zona) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    @Test
    void bloqueaTrasCincoFallosYLiberaA15Minutos() {
        RelojManual reloj = new RelojManual();
        LimitadorIntentos limitador = new LimitadorIntentos(reloj);

        for (int i = 0; i < 4; i++) limitador.registrarFallo("a@duoc.cl|ip");
        assertThat(limitador.segundosBloqueado("a@duoc.cl|ip")).isZero();

        limitador.registrarFallo("a@duoc.cl|ip");
        assertThat(limitador.segundosBloqueado("a@duoc.cl|ip")).isEqualTo(15 * 60);
        assertThat(limitador.segundosBloqueado("otro@duoc.cl|ip")).isZero();

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(15));
        assertThat(limitador.segundosBloqueado("a@duoc.cl|ip")).isZero();
    }

    @Test
    void unLoginCorrectoReiniciaElConteo() {
        LimitadorIntentos limitador = new LimitadorIntentos(new RelojManual());
        for (int i = 0; i < 4; i++) limitador.registrarFallo("a|ip");
        limitador.limpiar("a|ip");
        limitador.registrarFallo("a|ip");
        assertThat(limitador.segundosBloqueado("a|ip")).isZero();
    }
}
