package cl_duoc.chstore_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Cambio de estado de una orden desde el panel (por ejemplo, de "Pendiente de despacho" a "Despachada"). */
@Schema(name = "BoletaCambioEstado")
public record ActualizarBoletaRequest(
        @Schema(example = "Despachada",
                allowableValues = {"Pendiente de despacho", "En preparación", "Despachada", "Entregada"})
        @NotBlank(message = "Indica el nuevo estado.")
        String estado) {
}
