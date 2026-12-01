package cl_duoc.chstore_backend.dto;

import java.util.List;

import cl_duoc.chstore_backend.model.Producto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Producto tal como viaja por la API (entrada y salida). La categoría va por su nombre.
 * Al crear son obligatorios código, nombre, precio, stock y categoría;
 * al actualizar, solo cambian los campos enviados.
 */
@Schema(name = "Producto")
public record ProductoDto(
        @Schema(example = "VES-001", minLength = 3, maxLength = 20)
        @Size(min = 3, max = 20, message = "El código debe tener entre 3 y 20 caracteres.")
        String codigo,

        @Schema(example = "Vestido Largo Tropic Negro", maxLength = 100)
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
        String nombre,

        @Schema(example = "Vestido largo con escote regulable.", maxLength = 500)
        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres.")
        String descripcion,

        @Schema(description = "Precio en pesos chilenos", example = "20000")
        @Min(value = 0, message = "El precio no puede ser negativo.")
        Integer precio,

        @Schema(description = "Porcentaje de oferta (0 a 90)", example = "10")
        @Min(value = 0, message = "El descuento no puede ser negativo.")
        @Max(value = 90, message = "El descuento no puede superar el 90%.")
        Integer descuento,

        @Schema(example = "12")
        @Min(value = 0, message = "El stock no puede ser negativo.")
        Integer stock,

        @Schema(example = "3")
        @Min(value = 0, message = "El stock crítico no puede ser negativo.")
        Integer stockCritico,

        @Schema(description = "Nombre de una categoría existente", example = "Vestidos")
        @Size(max = 50, message = "La categoría no puede superar los 50 caracteres.")
        String categoria,

        @Schema(example = "Elegante / Noche", maxLength = 100)
        @Size(max = 100, message = "Los atributos no pueden superar los 100 caracteres.")
        String atributos,

        @Schema(example = "https://ejemplo.cl/vestido.webp", maxLength = 500)
        @Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres.")
        String imagen,

        List<@Size(max = 500, message = "Cada URL de la galería puede tener hasta 500 caracteres.") String> galeria) {

    public static ProductoDto desde(Producto p) {
        return new ProductoDto(p.getCodigo(), p.getNombre(), p.getDescripcion(), p.getPrecio(), p.getDescuento(),
                p.getStock(), p.getStockCritico(), p.getCategoria().getNombre(), p.getAtributos(), p.getImagen(),
                List.copyOf(p.getGaleria()));
    }
}
