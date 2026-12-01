package cl_duoc.chstore_backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Error esperado de una regla de negocio (dato inválido, registro inexistente,
 * conflicto). Lleva el código HTTP y, si aplica, el campo que lo causó.
 */
public class ErrorNegocio extends RuntimeException {

    private final HttpStatus estado;
    private final String campo;

    public ErrorNegocio(HttpStatus estado, String mensaje, String campo) {
        super(mensaje);
        this.estado = estado;
        this.campo = campo;
    }

    public static ErrorNegocio invalido(String mensaje, String campo) {
        return new ErrorNegocio(HttpStatus.BAD_REQUEST, mensaje, campo);
    }

    public static ErrorNegocio noEncontrado(String mensaje) {
        return new ErrorNegocio(HttpStatus.NOT_FOUND, mensaje, null);
    }

    public static ErrorNegocio conflicto(String mensaje, String campo) {
        return new ErrorNegocio(HttpStatus.CONFLICT, mensaje, campo);
    }

    public static ErrorNegocio prohibido(String mensaje) {
        return new ErrorNegocio(HttpStatus.FORBIDDEN, mensaje, null);
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public String getCampo() {
        return campo;
    }
}
