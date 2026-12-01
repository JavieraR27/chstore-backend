package cl_duoc.chstore_backend.security;

import cl_duoc.chstore_backend.model.Rol;
import cl_duoc.chstore_backend.model.Usuario;

/**
 * Quién hace la petición, según el token JWT validado. Los servicios lo reciben
 * para aplicar reglas que dependen del usuario (por ejemplo, editar solo su cuenta).
 */
public record UsuarioAutenticado(Long id, String run, String correo, Rol rol) {

    public static UsuarioAutenticado desde(Usuario usuario) {
        return new UsuarioAutenticado(usuario.getId(), usuario.getRun(), usuario.getCorreo(), usuario.getRol());
    }

    public boolean esAdmin() {
        return rol == Rol.Administrador;
    }

    /** Administrador o Vendedor. */
    public boolean esPersonal() {
        return rol == Rol.Administrador || rol == Rol.Vendedor;
    }
}
