package cl_duoc.chstore_backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Entradas y salidas de la autenticación. */
public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(name = "LoginEntrada")
    public record LoginRequest(
            @Schema(example = "admin@duoc.cl") @NotBlank(message = "Ingresa tu correo.") String correo,
            @Schema(example = "demo1234") @NotBlank(message = "Ingresa tu contraseña.") String password) {
    }

    @Schema(name = "RenovarEntrada")
    public record RefreshRequest(
            @NotBlank(message = "Falta el refresh token.") String refreshToken) {
    }

    @Schema(name = "Sesion", description = "Tokens emitidos al iniciar sesión o al renovarla")
    public record SesionResponse(
            @Schema(description = "Access token JWT; se envía en Authorization: Bearer <token>") String token,
            @Schema(description = "Refresh token JWT; sirve una sola vez para obtener un par nuevo") String refreshToken,
            @Schema(description = "Segundos de vida del access token", example = "1800") long expiraEn,
            UsuarioDto usuario) {
    }

    @Schema(name = "UsuarioActual")
    public record UsuarioActualResponse(UsuarioDto usuario) {
    }
}
