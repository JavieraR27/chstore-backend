package cl_duoc.chstore_backend.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Frena los ataques de fuerza bruta al login: tras 5 intentos fallidos seguidos
 * con el mismo correo desde la misma IP, bloquea esa combinación por 15 minutos.
 * Se guarda en memoria (se reinicia con el servidor).
 */
@Component
public class LimitadorIntentos {

    static final int MAX_INTENTOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);

    private record Registro(int intentos, Instant hasta) {
    }

    private final Map<String, Registro> fallos = new ConcurrentHashMap<>();
    private final Clock reloj;

    public LimitadorIntentos() {
        this(Clock.systemUTC());
    }

    LimitadorIntentos(Clock reloj) {
        this.reloj = reloj;
    }

    /** Segundos que faltan para poder reintentar (0 si no está bloqueado). */
    public long segundosBloqueado(String clave) {
        Registro registro = fallos.get(clave);
        if (registro == null || registro.hasta() == null) return 0;
        long faltan = Duration.between(reloj.instant(), registro.hasta()).toSeconds();
        if (faltan <= 0) {
            fallos.remove(clave);
            return 0;
        }
        return faltan;
    }

    public void registrarFallo(String clave) {
        fallos.compute(clave, (k, actual) -> {
            int intentos = (actual == null ? 0 : actual.intentos()) + 1;
            Instant hasta = intentos >= MAX_INTENTOS ? reloj.instant().plus(BLOQUEO) : null;
            return new Registro(intentos, hasta);
        });
    }

    public void limpiar(String clave) {
        fallos.remove(clave);
    }

    public void reiniciar() {
        fallos.clear();
    }
}
