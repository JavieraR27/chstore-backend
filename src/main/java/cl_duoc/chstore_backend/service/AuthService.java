package cl_duoc.chstore_backend.service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl_duoc.chstore_backend.dto.AuthDtos.LoginRequest;
import cl_duoc.chstore_backend.dto.AuthDtos.SesionResponse;
import cl_duoc.chstore_backend.dto.UsuarioDto;
import cl_duoc.chstore_backend.exception.ErrorNegocio;
import cl_duoc.chstore_backend.model.RefreshToken;
import cl_duoc.chstore_backend.model.Usuario;
import cl_duoc.chstore_backend.repository.RefreshTokenRepository;
import cl_duoc.chstore_backend.repository.UsuarioRepository;
import cl_duoc.chstore_backend.security.JwtService;
import cl_duoc.chstore_backend.security.LimitadorIntentos;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

/**
 * Inicio, renovación y cierre de sesión.
 * - Login: compara la contraseña con su hash BCrypt y entrega un access token
 *   (30 min) y un refresh token (7 días).
 * - Renovación: cada refresh token sirve una sola vez (rotación). Si alguien
 *   reutiliza uno ya usado, se cierran todas las sesiones de esa cuenta.
 * - Un correo inexistente y una contraseña incorrecta dan el mismo mensaje,
 *   para no revelar qué correos están registrados.
 */
@Service
@Transactional
public class AuthService {

    private static final String CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos.";

    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository sesiones;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LimitadorIntentos limitador;
    /** Hash de relleno: si el correo no existe igual se ejecuta BCrypt y la respuesta tarda lo mismo. */
    private final String hashRelleno;

    public AuthService(UsuarioRepository usuarios, RefreshTokenRepository sesiones, PasswordEncoder encoder,
            JwtService jwt, LimitadorIntentos limitador) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.encoder = encoder;
        this.jwt = jwt;
        this.limitador = limitador;
        this.hashRelleno = encoder.encode(UUID.randomUUID().toString());
    }

    /** @param origen IP del cliente, para el límite de intentos */
    public SesionResponse login(LoginRequest datos, String origen) {
        String correo = datos.correo().trim().toLowerCase(Locale.ROOT);
        String clave = correo + "|" + origen;
        long espera = limitador.segundosBloqueado(clave);
        if (espera > 0) throw new LoginBloqueado(espera);

        Usuario usuario = usuarios.findByCorreoIgnoreCase(correo).orElse(null);
        boolean correcta = encoder.matches(datos.password(), usuario != null ? usuario.getPasswordHash() : hashRelleno);
        if (usuario == null || !correcta) {
            limitador.registrarFallo(clave);
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS, null);
        }
        limitador.limpiar(clave);
        return abrirSesion(usuario);
    }

    /**
     * Canjea un refresh token vigente por un par nuevo.
     * noRollbackFor: si se detecta un token reutilizado, el cierre de sesiones debe quedar guardado aunque se responda 401.
     */
    @Transactional(noRollbackFor = ErrorNegocio.class)
    public SesionResponse renovar(String refreshToken) {
        Claims claims;
        try {
            claims = jwt.validar(refreshToken, JwtService.TIPO_REFRESH);
        } catch (JwtException | IllegalArgumentException e) {
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "La sesión expiró. Vuelve a iniciar sesión.", null);
        }
        Usuario usuario = usuarios.findById(Long.valueOf(claims.getSubject()))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "La cuenta ya no existe.", null));

        RefreshToken guardado = sesiones.findById(claims.getId()).orElse(null);
        if (guardado == null) {
            // Token firmado por nosotros pero ya usado o cerrado: posible robo, se cierran todas sus sesiones
            sesiones.deleteByUsuario(usuario);
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida. Vuelve a iniciar sesión.", null);
        }
        sesiones.delete(guardado);
        return abrirSesion(usuario);
    }

    /** Cierra la sesión: el refresh token deja de servir. El access token vence solo (máx. 30 min). */
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) return;
        try {
            sesiones.deleteById(jwt.validar(refreshToken, JwtService.TIPO_REFRESH).getId());
        } catch (JwtException | IllegalArgumentException e) {
            // token inválido o vencido: no hay nada que cerrar
        }
    }

    @Transactional(readOnly = true)
    public UsuarioDto usuarioActual(Long id) {
        return usuarios.findById(id).map(UsuarioDto::desde)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "La cuenta ya no existe.", null));
    }

    private SesionResponse abrirSesion(Usuario usuario) {
        String jti = UUID.randomUUID().toString();
        Instant expira = jwt.vencimientoRefresh();
        sesiones.save(new RefreshToken(jti, usuario, expira));
        return new SesionResponse(jwt.generarAccess(usuario), jwt.generarRefresh(usuario, jti, expira),
                jwt.segundosAccess(), UsuarioDto.desde(usuario));
    }

    /** Limpieza diaria de refresh tokens vencidos. */
    @Scheduled(cron = "0 0 4 * * *")
    public void limpiarSesionesVencidas() {
        sesiones.deleteVencidos(Instant.now());
    }

    /** Demasiados intentos fallidos (429 con el tiempo de espera). */
    public static class LoginBloqueado extends ErrorNegocio {
        private final long segundos;

        public LoginBloqueado(long segundos) {
            super(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos fallidos. Intenta de nuevo más tarde.", null);
            this.segundos = segundos;
        }

        public long getSegundos() {
            return segundos;
        }
    }
}
