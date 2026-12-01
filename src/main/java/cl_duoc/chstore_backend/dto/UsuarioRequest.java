package cl_duoc.chstore_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada de una cuenta (registro, creación y edición).
 * Los obligatorios y las reglas de RUN y correo se revisan en UsuarioService.
 * Al actualizar solo cambian los campos enviados.
 */
@Schema(name = "UsuarioEntrada")
public record UsuarioRequest(
        @Schema(description = "Sin puntos ni guion", example = "19011029K") String run,

        @Schema(example = "Javiera")
        @Size(max = 50, message = "El nombre no puede superar los 50 caracteres.")
        String nombre,

        @Schema(example = "Rojas")
        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
        String apellidos,

        @Schema(description = "Solo @duoc.cl, @profesor.duoc.cl o @gmail.com", example = "javiera@duoc.cl")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        String correo,

        @Schema(description = "Solo lo considera un Administrador", example = "Cliente", allowableValues = {"Administrador", "Vendedor", "Cliente"})
        String tipoUsuario,

        @Schema(example = "RM")
        @Size(max = 10, message = "La región no es válida.")
        String region,

        @Schema(example = "Santiago")
        @Size(max = 60, message = "La comuna no puede superar los 60 caracteres.")
        String comuna,

        @Schema(example = "Av. Siempre Viva 742")
        @Size(max = 300, message = "La dirección no puede superar los 300 caracteres.")
        String direccion,

        @Schema(example = "+56912345678")
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "El teléfono no es válido.")
        String telefono,

        @Schema(example = "2000-01-31")
        @Pattern(regexp = "^$|^\\d{4}-\\d{2}-\\d{2}$", message = "La fecha de nacimiento debe tener el formato AAAA-MM-DD.")
        String fechaNacimiento,

        @Schema(description = "Entre 4 y 64 caracteres. Obligatoria al crear.", example = "demo1234", accessMode = Schema.AccessMode.WRITE_ONLY)
        String password) {
}
