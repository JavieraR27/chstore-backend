package cl_duoc.chstore_backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

/** Formato común de los errores; el frontend muestra el mensaje y marca el campo indicado. */
@Schema(name = "Error")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDto(
        @Schema(example = "false") boolean exito,
        @Schema(description = "Explicación del error para mostrar al usuario", example = "Descripción del error.") String mensaje,
        @Schema(description = "Campo que causó el error; solo aparece en errores de validación o de datos duplicados",
                nullable = true, example = "null") String campo) {

    public static ErrorDto de(String mensaje, String campo) {
        return new ErrorDto(false, mensaje, campo);
    }
}
