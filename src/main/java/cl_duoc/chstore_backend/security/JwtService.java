package cl_duoc.chstore_backend.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import cl_duoc.chstore_backend.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Genera y valida los JWT firmados con HMAC-SHA256.
 * - Access token (30 min): se envía en cada petición (Authorization: Bearer).
 *   Lleva el id del usuario (sub), su correo y su rol.
 * - Refresh token (7 días): solo sirve en /auth/refresh para obtener un par nuevo.
 *   Su jti debe existir en la tabla refresh_token.
 * El claim "tipo" impide usar un refresh token como access token y viceversa.
 */
@Service
public class JwtService {

    public static final String TIPO_ACCESS = "access";
    public static final String TIPO_REFRESH = "refresh";
    private static final String EMISOR = "chstore-api";

    private final SecretKey clave;
    private final Duration vidaAccess;
    private final Duration vidaRefresh;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
            @Value("${app.jwt.access-minutos}") long accessMinutos,
            @Value("${app.jwt.refresh-dias}") long refreshDias) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret (JWT_SECRET) debe tener al menos 32 bytes para HS256.");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.vidaAccess = Duration.ofMinutes(accessMinutos);
        this.vidaRefresh = Duration.ofDays(refreshDias);
    }

    public String generarAccess(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .issuer(EMISOR)
                .subject(String.valueOf(usuario.getId()))
                .claim("correo", usuario.getCorreo())
                .claim("rol", usuario.getRol().name())
                .claim("tipo", TIPO_ACCESS)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(vidaAccess)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public String generarRefresh(Usuario usuario, String jti, Instant expira) {
        return Jwts.builder()
                .issuer(EMISOR)
                .subject(String.valueOf(usuario.getId()))
                .id(jti)
                .claim("tipo", TIPO_REFRESH)
                .issuedAt(new Date())
                .expiration(Date.from(expira))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** Vencimiento que tendrá un refresh token emitido ahora. */
    public Instant vencimientoRefresh() {
        return Instant.now().plus(vidaRefresh);
    }

    public long segundosAccess() {
        return vidaAccess.toSeconds();
    }

    /**
     * Verifica firma, emisor, vencimiento y tipo.
     * @throws JwtException si el token no es válido, venció o es de otro tipo
     */
    public Claims validar(String token, String tipoEsperado) {
        var jws = Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(EMISOR)
                .build()
                .parseSignedClaims(token);
        // Solo se acepta el algoritmo con que firmamos (evita tokens firmados con otro algoritmo)
        if (!Jwts.SIG.HS256.getId().equals(jws.getHeader().getAlgorithm())) {
            throw new JwtException("Algoritmo de firma no permitido.");
        }
        Claims claims = jws.getPayload();
        if (!tipoEsperado.equals(claims.get("tipo", String.class))) {
            throw new JwtException("El token no es de tipo " + tipoEsperado + ".");
        }
        return claims;
    }
}
