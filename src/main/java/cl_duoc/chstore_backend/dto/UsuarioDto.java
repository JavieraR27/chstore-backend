package cl_duoc.chstore_backend.dto;

import cl_duoc.chstore_backend.model.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

/** Datos públicos de una cuenta (respuesta). Nunca incluye la contraseña. */
@Schema(name = "Usuario")
public record UsuarioDto(
        @Schema(example = "111111111") String run,
        @Schema(example = "Admin") String nombre,
        @Schema(example = "Demo") String apellidos,
        @Schema(example = "admin@duoc.cl") String correo,
        @Schema(description = "Perfil: Administrador, Vendedor o Cliente", example = "Administrador") String tipoUsuario,
        @Schema(description = "Código de región", example = "RM") String region,
        @Schema(example = "Santiago") String comuna,
        @Schema(example = "Calle Demo 100") String direccion,
        @Schema(example = "+56912345678") String telefono,
        @Schema(description = "AAAA-MM-DD", example = "2000-01-31") String fechaNacimiento) {

    public static UsuarioDto desde(Usuario u) {
        return new UsuarioDto(u.getRun(), u.getNombre(), u.getApellidos(), u.getCorreo(), u.getRol().name(),
                u.getRegion(), u.getComuna(), u.getDireccion(), u.getTelefono(), u.getFechaNacimiento());
    }
}
