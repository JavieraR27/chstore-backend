package cl_duoc.chstore_backend.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl_duoc.chstore_backend.dto.UsuarioDto;
import cl_duoc.chstore_backend.dto.UsuarioRequest;
import cl_duoc.chstore_backend.exception.ErrorNegocio;
import cl_duoc.chstore_backend.model.Rol;
import cl_duoc.chstore_backend.model.Usuario;
import cl_duoc.chstore_backend.repository.BoletaRepository;
import cl_duoc.chstore_backend.repository.RefreshTokenRepository;
import cl_duoc.chstore_backend.repository.UsuarioRepository;
import cl_duoc.chstore_backend.security.UsuarioAutenticado;

/**
 * Reglas de negocio de las cuentas:
 * - RUN y correo son únicos; el RUN se valida con su dígito verificador y el
 *   correo debe ser @duoc.cl, @profesor.duoc.cl o @gmail.com.
 * - Las contraseñas se guardan con BCrypt (entre 4 y 64 caracteres).
 * - El registro público siempre crea un Cliente; solo el Administrador asigna perfiles.
 * - Cada usuario puede ver y editar sus datos personales, pero no su RUN, correo,
 *   perfil ni contraseña (eso lo cambia el Administrador).
 * - Nadie puede eliminar su propia cuenta.
 */
@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final BoletaRepository boletas;
    private final RefreshTokenRepository sesiones;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, BoletaRepository boletas, RefreshTokenRepository sesiones,
            PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.boletas = boletas;
        this.sesiones = sesiones;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar() {
        return usuarios.findAllByOrderByIdAsc().stream().map(UsuarioDto::desde).toList();
    }

    /** El Administrador ve cualquier cuenta; los demás, solo la suya. */
    @Transactional(readOnly = true)
    public UsuarioDto obtener(String run, UsuarioAutenticado actor) {
        Usuario usuario = buscar(run);
        exigirAdminOPropia(usuario, actor);
        return UsuarioDto.desde(usuario);
    }

    /** Registro público desde la tienda: el perfil siempre es Cliente. */
    public UsuarioDto registrar(UsuarioRequest datos) {
        return UsuarioDto.desde(usuarios.save(nuevo(datos, Rol.Cliente)));
    }

    /** Creación desde el panel (solo Administrador): se puede elegir el perfil. */
    public UsuarioDto crear(UsuarioRequest datos) {
        return UsuarioDto.desde(usuarios.save(nuevo(datos, rol(datos.tipoUsuario()))));
    }

    /** Actualiza solo los campos enviados, según lo que el actor puede cambiar. */
    public UsuarioDto actualizar(String run, UsuarioRequest cambios, UsuarioAutenticado actor) {
        Usuario usuario = buscar(run);
        exigirAdminOPropia(usuario, actor);

        if (cambios.nombre() != null) usuario.setNombre(Validaciones.requerido(cambios.nombre(), "nombre", "nombre"));
        if (cambios.apellidos() != null) usuario.setApellidos(Validaciones.requerido(cambios.apellidos(), "apellidos", "apellidos"));
        if (cambios.region() != null) usuario.setRegion(Validaciones.requerido(cambios.region(), "region", "región"));
        if (cambios.comuna() != null) usuario.setComuna(Validaciones.requerido(cambios.comuna(), "comuna", "comuna"));
        if (cambios.direccion() != null) usuario.setDireccion(Validaciones.requerido(cambios.direccion(), "direccion", "dirección"));
        if (cambios.telefono() != null) usuario.setTelefono(Validaciones.opcional(cambios.telefono()));
        if (cambios.fechaNacimiento() != null) usuario.setFechaNacimiento(Validaciones.opcional(cambios.fechaNacimiento()));

        // Datos de identidad y acceso: solo el Administrador
        if (actor.esAdmin()) {
            if (cambios.run() != null) {
                String nuevoRun = Validaciones.run(cambios.run());
                if (!nuevoRun.equalsIgnoreCase(usuario.getRun()) && usuarios.existsByRunIgnoreCase(nuevoRun)) {
                    throw ErrorNegocio.conflicto("Ya existe una cuenta con este RUN.", "run");
                }
                usuario.setRun(nuevoRun);
            }
            if (cambios.correo() != null) {
                String nuevoCorreo = Validaciones.correo(cambios.correo());
                if (!nuevoCorreo.equalsIgnoreCase(usuario.getCorreo()) && usuarios.existsByCorreoIgnoreCase(nuevoCorreo)) {
                    throw ErrorNegocio.conflicto("Ya existe una cuenta con este correo.", "correo");
                }
                usuario.setCorreo(nuevoCorreo);
            }
            if (cambios.tipoUsuario() != null) usuario.setRol(rol(cambios.tipoUsuario()));
            if (cambios.password() != null && !cambios.password().isEmpty()) {
                usuario.setPasswordHash(encoder.encode(Validaciones.password(cambios.password())));
                sesiones.deleteByUsuario(usuario); // cierra las sesiones abiertas con la clave anterior
            }
        }
        return UsuarioDto.desde(usuario);
    }

    public void eliminar(String run, UsuarioAutenticado actor) {
        Usuario usuario = buscar(run);
        if (usuario.getId().equals(actor.id())) {
            throw ErrorNegocio.conflicto("No puedes eliminar tu propia cuenta.", null);
        }
        // Sus compras se conservan (quedan como compras sin cuenta asociada)
        boletas.findByUsuario(usuario).forEach(boleta -> boleta.setUsuario(null));
        sesiones.deleteByUsuario(usuario);
        usuarios.delete(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscar(String run) {
        return usuarios.findByRunIgnoreCase(run == null ? "" : run.trim())
                .orElseThrow(() -> ErrorNegocio.noEncontrado("El usuario con RUN \"" + run + "\" no existe."));
    }

    private Usuario nuevo(UsuarioRequest datos, Rol rol) {
        String run = Validaciones.run(datos.run());
        String correo = Validaciones.correo(datos.correo());
        if (usuarios.existsByRunIgnoreCase(run)) throw ErrorNegocio.conflicto("Ya existe una cuenta con este RUN.", "run");
        if (usuarios.existsByCorreoIgnoreCase(correo)) throw ErrorNegocio.conflicto("Ya existe una cuenta con este correo.", "correo");

        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setCorreo(correo);
        usuario.setNombre(Validaciones.requerido(datos.nombre(), "nombre", "nombre"));
        usuario.setApellidos(Validaciones.requerido(datos.apellidos(), "apellidos", "apellidos"));
        usuario.setRegion(Validaciones.requerido(datos.region(), "region", "región"));
        usuario.setComuna(Validaciones.requerido(datos.comuna(), "comuna", "comuna"));
        usuario.setDireccion(Validaciones.requerido(datos.direccion(), "direccion", "dirección"));
        usuario.setTelefono(Validaciones.opcional(datos.telefono()));
        usuario.setFechaNacimiento(Validaciones.opcional(datos.fechaNacimiento()));
        usuario.setPasswordHash(encoder.encode(Validaciones.password(datos.password())));
        usuario.setRol(rol);
        return usuario;
    }

    private static Rol rol(String tipoUsuario) {
        String texto = Validaciones.requerido(tipoUsuario, "tipoUsuario", "tipo de usuario");
        for (Rol rol : Rol.values()) {
            if (rol.name().equalsIgnoreCase(texto)) return rol;
        }
        throw ErrorNegocio.invalido("El tipo de usuario debe ser Administrador, Vendedor o Cliente.", "tipoUsuario");
    }

    private static void exigirAdminOPropia(Usuario usuario, UsuarioAutenticado actor) {
        if (actor == null || (!actor.esAdmin() && !usuario.getId().equals(actor.id()))) {
            throw ErrorNegocio.prohibido("Solo puedes ver o editar tu propia cuenta.");
        }
    }
}
