package cl_duoc.chstore_backend.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import cl_duoc.chstore_backend.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lee el header "Authorization: Bearer <token>" de cada petición.
 * Si el access token es válido y el usuario sigue existiendo, registra en Spring
 * Security quién es y su rol actual (leído de la base, así un cambio de perfil o
 * una cuenta eliminada se aplican de inmediato).
 * Si el token falta o no sirve, la petición sigue como anónima: las rutas
 * públicas responden igual y las protegidas devuelven 401.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Atributo de la petición con el motivo por el que el token no se aceptó (lo usa la respuesta 401). */
    public static final String MOTIVO_TOKEN = "chstore.motivoToken";

    private final JwtService jwt;
    private final UsuarioRepository usuarios;

    public JwtAuthFilter(JwtService jwt, UsuarioRepository usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwt.validar(header.substring(7).trim(), JwtService.TIPO_ACCESS);
                usuarios.findById(Long.valueOf(claims.getSubject())).ifPresentOrElse(usuario -> {
                    UsuarioAutenticado principal = UsuarioAutenticado.desde(usuario);
                    var autenticacion = new UsernamePasswordAuthenticationToken(principal, null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())));
                    SecurityContextHolder.getContext().setAuthentication(autenticacion);
                }, () -> request.setAttribute(MOTIVO_TOKEN, "La cuenta asociada a la sesión ya no existe."));
            } catch (ExpiredJwtException e) {
                request.setAttribute(MOTIVO_TOKEN, "Tu sesión expiró. Vuelve a iniciar sesión.");
            } catch (JwtException | IllegalArgumentException e) {
                request.setAttribute(MOTIVO_TOKEN, "El token de sesión no es válido.");
            }
        }
        cadena.doFilter(request, response);
    }
}
