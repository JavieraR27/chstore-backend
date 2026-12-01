package cl_duoc.chstore_backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl_duoc.chstore_backend.dto.AuthDtos.LoginRequest;
import cl_duoc.chstore_backend.dto.AuthDtos.RefreshRequest;
import cl_duoc.chstore_backend.dto.AuthDtos.SesionResponse;
import cl_duoc.chstore_backend.dto.AuthDtos.UsuarioActualResponse;
import cl_duoc.chstore_backend.dto.ErrorDto;
import cl_duoc.chstore_backend.dto.UsuarioRequest;
import cl_duoc.chstore_backend.security.UsuarioAutenticado;
import cl_duoc.chstore_backend.service.AuthService;
import cl_duoc.chstore_backend.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión con JWT, registro, renovación y cierre de sesión")
public class AuthController {

    private final AuthService auth;
    private final UsuarioService usuarios;

    public AuthController(AuthService auth, UsuarioService usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Iniciar sesión",
            description = "Valida correo y contraseña y entrega un access token (30 min) y un refresh token (7 días). "
                    + "Tras 5 intentos fallidos desde la misma IP, el correo se bloquea 15 minutos (429).")
    @ApiResponse(responseCode = "200", description = "Sesión iniciada")
    @ApiResponse(responseCode = "400", description = "Faltan datos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "429", description = "Demasiados intentos fallidos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public SesionResponse login(@Valid @RequestBody LoginRequest datos, HttpServletRequest request) {
        return auth.login(datos, request.getRemoteAddr());
    }

    @PostMapping("/registro")
    @SecurityRequirements
    @Operation(summary = "Registrarse como cliente",
            description = "Crea una cuenta con perfil Cliente (el perfil enviado se ignora). Requiere RUN válido, correo @duoc.cl, @profesor.duoc.cl o @gmail.com y contraseña de 4 a 64 caracteres.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "RUN o correo ya registrados", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<UsuarioActualResponse> registro(@Valid @RequestBody UsuarioRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new UsuarioActualResponse(usuarios.registrar(datos)));
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Renovar la sesión",
            description = "Canjea un refresh token vigente por un par nuevo de tokens. Cada refresh token sirve una sola vez; "
                    + "si se reutiliza uno ya canjeado, se cierran todas las sesiones de la cuenta.")
    @ApiResponse(responseCode = "200", description = "Tokens renovados")
    @ApiResponse(responseCode = "401", description = "Refresh token vencido, inválido o ya usado", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public SesionResponse renovar(@Valid @RequestBody RefreshRequest datos) {
        return auth.renovar(datos.refreshToken());
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión", description = "Invalida el refresh token enviado. Requiere el access token.")
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequest datos) {
        auth.logout(datos == null ? null : datos.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Usuario de la sesión actual",
            description = "Devuelve los datos de la cuenta dueña del token. El frontend lo usa al recargar la página para restaurar la sesión.")
    @ApiResponse(responseCode = "200", description = "Usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Sin sesión o token vencido", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public UsuarioActualResponse me(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        return new UsuarioActualResponse(auth.usuarioActual(actor.id()));
    }
}
