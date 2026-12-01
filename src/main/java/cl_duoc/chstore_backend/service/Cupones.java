package cl_duoc.chstore_backend.service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Cupones vigentes y su porcentaje de descuento (los mismos que muestra el frontend en utils/carrito.js). */
public final class Cupones {

    public static final Map<String, Integer> VIGENTES = Map.of(
            "DESCUENTO20", 20,
            "CHSTORE10", 10,
            "BIENVENIDA10", 10,
            "VERANO20", 20,
            "DUOC15", 15);

    private Cupones() {
    }

    public static Optional<Integer> porcentaje(String cupon) {
        if (cupon == null) return Optional.empty();
        return Optional.ofNullable(VIGENTES.get(cupon.trim().toUpperCase(Locale.ROOT)));
    }
}
