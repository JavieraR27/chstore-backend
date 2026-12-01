package cl_duoc.chstore_backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl_duoc.chstore_backend.dto.ErrorDto;
import cl_duoc.chstore_backend.dto.UsuarioDto;
import cl_duoc.chstore_backend.dto.UsuarioRequest;
import cl_duoc.chstore_backend.security.UsuarioAutenticado;
import cl_duoc.chstore_backend.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Gestión de cuentas (Administrador). Cada usuario puede ver y editar sus datos personales.")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios", description = "Solo Administrador.")
    @ApiResponse(responseCode = "200", description = "Listado")
    @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public List<UsuarioDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/{run}")
    @Operation(summary = "Obtener un usuario por RUN", description = "El Administrador ve cualquiera; los demás, solo su cuenta.")
    @ApiResponse(responseCode = "200", description = "Usuario encontrado")
    @ApiResponse(responseCode = "403", description = "No es su cuenta", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public UsuarioDto obtener(@Parameter(example = "111111111") @PathVariable String run,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        return servicio.obtener(run, actor);
    }

    @PostMapping
    @Operation(summary = "Crear un usuario", description = "Solo Administrador. Permite elegir el perfil (tipoUsuario). La contraseña es obligatoria.")
    @ApiResponse(responseCode = "201", description = "Creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos (RUN, correo, contraseña...)", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "RUN o correo ya registrados", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<UsuarioDto> crear(@Valid @RequestBody UsuarioRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(datos));
    }

    @PutMapping("/{run}")
    @Operation(summary = "Actualizar un usuario",
            description = "Cambia solo los campos enviados. Un usuario puede editar sus datos personales; "
                    + "RUN, correo, perfil y contraseña solo los cambia el Administrador (si los envía otro perfil, se ignoran).")
    @ApiResponse(responseCode = "200", description = "Actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "No es su cuenta", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "RUN o correo ya en uso", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public UsuarioDto actualizar(@Parameter(example = "333333333") @PathVariable String run, @Valid @RequestBody UsuarioRequest cambios,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        return servicio.actualizar(run, cambios, actor);
    }

    @DeleteMapping("/{run}")
    @Operation(summary = "Eliminar un usuario", description = "Solo Administrador. No puede eliminar su propia cuenta; las compras del usuario se conservan.")
    @ApiResponse(responseCode = "204", description = "Eliminado")
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "Intenta eliminar su propia cuenta", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<Void> eliminar(@PathVariable String run,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        servicio.eliminar(run, actor);
        return ResponseEntity.noContent().build();
    }
}
