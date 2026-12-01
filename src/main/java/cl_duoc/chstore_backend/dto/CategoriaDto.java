package cl_duoc.chstore_backend.dto;

import cl_duoc.chstore_backend.model.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * Categoría tal como viaja por la API (entrada y salida).
 * Al crear, el nombre es obligatorio; al actualizar, solo cambian los campos enviados.
 */
@Schema(name = "Categoria")
public record CategoriaDto(
        @Schema(example = "Vestidos", maxLength = 50)
        @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
        String nombre,

        @Schema(example = "Vestidos largos, midi y cortos", maxLength = 200)
        @Size(max = 200, message = "La descripción no puede superar los 200 caracteres.")
        String descripcion) {

    public static CategoriaDto desde(Categoria categoria) {
        return new CategoriaDto(categoria.getNombre(), categoria.getDescripcion());
    }
}
