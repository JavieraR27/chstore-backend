package cl_duoc.chstore_backend.model;

import java.util.Arrays;
import java.util.Optional;

/** Estados posibles de una boleta, con el texto que muestra el frontend. */
public enum EstadoBoleta {
    PENDIENTE_PAGO("Pendiente de pago"),
    PAGO_RECHAZADO("Pago rechazado"),
    PENDIENTE_DESPACHO("Pendiente de despacho"),
    EN_PREPARACION("En preparación"),
    DESPACHADA("Despachada"),
    ENTREGADA("Entregada");

    private final String texto;

    EstadoBoleta(String texto) {
        this.texto = texto;
    }

    public String getTexto() {
        return texto;
    }

    /** El pago fue aprobado: cuenta como venta y su stock ya se descontó. */
    public boolean esVenta() {
        return this != PENDIENTE_PAGO && this != PAGO_RECHAZADO;
    }

    public static Optional<EstadoBoleta> desdeTexto(String texto) {
        String buscado = texto == null ? "" : texto.trim();
        return Arrays.stream(values()).filter(e -> e.texto.equalsIgnoreCase(buscado)).findFirst();
    }
}
