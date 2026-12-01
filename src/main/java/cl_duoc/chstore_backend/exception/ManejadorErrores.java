package cl_duoc.chstore_backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import cl_duoc.chstore_backend.dto.ErrorDto;
import cl_duoc.chstore_backend.service.AuthService;

/**
 * Convierte las excepciones en respuestas JSON con el formato {exito, mensaje, campo}
 * y el código HTTP que corresponde (400, 403, 404, 405, 409 o 500).
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(ErrorNegocio.class)
    public ResponseEntity<ErrorDto> negocio(ErrorNegocio e) {
        return ResponseEntity.status(e.getEstado()).body(ErrorDto.de(e.getMessage(), e.getCampo()));
    }

    /** 429 con el header Retry-After (segundos que faltan para poder reintentar). */
    @ExceptionHandler(AuthService.LoginBloqueado.class)
    public ResponseEntity<ErrorDto> loginBloqueado(AuthService.LoginBloqueado e) {
        return ResponseEntity.status(e.getEstado())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.getSegundos()))
                .body(ErrorDto.de(e.getMessage(), null));
    }

    /** Falla de @Valid en el cuerpo: se informa el primer campo con error. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> validacion(MethodArgumentNotValidException e) {
        FieldError error = e.getBindingResult().getFieldErrors().stream().findFirst().orElse(null);
        String mensaje = error != null ? error.getDefaultMessage() : "Los datos enviados no son válidos.";
        String campo = error != null ? campoRaiz(error.getField()) : null;
        return ResponseEntity.badRequest().body(ErrorDto.de(mensaje, campo));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorDto> validacionParametros(HandlerMethodValidationException e) {
        String mensaje = e.getAllErrors().stream().findFirst()
                .map(err -> err.getDefaultMessage()).orElse("Los datos enviados no son válidos.");
        return ResponseEntity.badRequest().body(ErrorDto.de(mensaje, null));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDto> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(ErrorDto.de("El cuerpo no es un JSON válido o tiene tipos incorrectos.", null));
    }

    /** Respaldo para restricciones de la base (únicos, llaves foráneas) que no capturó el servicio. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDto> integridad(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorDto.de("La operación viola una restricción de los datos (registro duplicado o relacionado).", null));
    }

    /** Dos operaciones cambiaron el mismo registro a la vez (por ejemplo, el stock en dos compras simultáneas). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorDto> concurrencia(ObjectOptimisticLockingFailureException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorDto.de("El registro cambió mientras se procesaba la operación. Intenta nuevamente.", null));
    }

    /** @PreAuthorize rechazado: autenticado pero sin permiso. */
    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    public ResponseEntity<ErrorDto> sinPermiso(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ErrorDto.de("No tienes permiso para realizar esta acción.", null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorDto> rutaInexistente(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorDto.de("La ruta solicitada no existe.", null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDto> metodoNoPermitido(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(ErrorDto.de("Método HTTP no permitido en esta ruta.", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDto> inesperado(Exception e) {
        log.error("Error no controlado", e);
        return ResponseEntity.internalServerError().body(ErrorDto.de("Ocurrió un error inesperado en el servidor.", null));
    }

    /** "items[0].codigo" -> "items"; "datosEntrega.calle" -> "calle". */
    private static String campoRaiz(String campo) {
        if (campo.startsWith("items[")) return "items";
        int punto = campo.lastIndexOf('.');
        return punto >= 0 ? campo.substring(punto + 1) : campo;
    }
}
