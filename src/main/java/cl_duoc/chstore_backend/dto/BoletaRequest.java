package cl_duoc.chstore_backend.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Compra enviada desde el checkout. El servidor no confía en los precios ni en el
 * total que envía el cliente: los recalcula con el catálogo y el cupón.
 */
@Schema(name = "BoletaEntrada")
public record BoletaRequest(
        @Schema(description = "Código de seguimiento; si no se envía, lo genera el servidor", example = "CH-8A3X1Z")
        @Size(max = 20, message = "El número no puede superar los 20 caracteres.")
        String numero,

        @Schema(example = "Javiera Rojas")
        @NotBlank(message = "Ingresa el nombre del cliente.")
        @Size(max = 150, message = "El nombre del cliente no puede superar los 150 caracteres.")
        String cliente,

        @Schema(example = "javiera@duoc.cl")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        String correo,

        @Schema(description = "Resultado del pago: 'Pendiente de despacho' (aprobado) o 'Pago rechazado'", example = "Pendiente de despacho")
        @NotBlank(message = "Indica el estado de la orden.")
        String estado,

        @Schema(example = "CHSTORE10")
        @Size(max = 20, message = "El cupón no es válido.")
        String cupon,

        @Valid DatosEntregaRequest datosEntrega,

        @NotEmpty(message = "La orden debe tener al menos un producto.")
        List<@Valid ItemRequest> items) {

    @Schema(name = "DatosEntregaEntrada")
    public record DatosEntregaRequest(
            @Size(max = 300, message = "La calle no puede superar los 300 caracteres.") String calle,
            @Size(max = 50, message = "El departamento no puede superar los 50 caracteres.") String departamento,
            @Size(max = 10, message = "La región no es válida.") String region,
            @Size(max = 60, message = "La comuna no puede superar los 60 caracteres.") String comuna,
            @Size(max = 500, message = "Las indicaciones no pueden superar los 500 caracteres.") String indicaciones) {
    }

    @Schema(name = "ItemBoletaEntrada")
    public record ItemRequest(
            @Schema(example = "VES-001")
            @NotBlank(message = "Cada producto debe indicar su código.")
            String codigo,

            @Schema(example = "M")
            @Size(max = 5, message = "La talla no es válida.")
            String talla,

            @Schema(example = "2")
            @Min(value = 1, message = "La cantidad mínima es 1.")
            @Max(value = 99, message = "La cantidad máxima por producto es 99.")
            int cantidad) {
    }
}
