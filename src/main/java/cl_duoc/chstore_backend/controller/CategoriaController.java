package cl_duoc.chstore_backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl_duoc.chstore_backend.dto.CategoriaDto;
import cl_duoc.chstore_backend.dto.ErrorDto;
import cl_duoc.chstore_backend.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías", description = "Lectura pública; crear, editar y eliminar solo Administrador")
public class CategoriaController {

    private final CategoriaService servicio;

    public CategoriaController(CategoriaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Listar categorías")
    public List<CategoriaDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/{nombre}")
    @SecurityRequirements
    @Operation(summary = "Obtener una categoría por nombre")
    @ApiResponse(responseCode = "200", description = "Categoría encontrada")
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public CategoriaDto obtener(@Parameter(example = "Vestidos") @PathVariable String nombre) {
        return servicio.obtener(nombre);
    }

    @PostMapping
    @Operation(summary = "Crear una categoría", description = "Solo Administrador. El nombre es obligatorio y único.")
    @ApiResponse(responseCode = "201", description = "Creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "Ya existe una categoría con ese nombre", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<CategoriaDto> crear(@Valid @RequestBody CategoriaDto datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(datos));
    }

    @PutMapping("/{nombre}")
    @Operation(summary = "Actualizar una categoría", description = "Solo Administrador. Cambia solo los campos enviados (también se puede renombrar).")
    @ApiResponse(responseCode = "200", description = "Actualizada")
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "El nuevo nombre ya está en uso", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public CategoriaDto actualizar(@Parameter(example = "Vestidos") @PathVariable String nombre, @Valid @RequestBody CategoriaDto cambios) {
        return servicio.actualizar(nombre, cambios);
    }

    @DeleteMapping("/{nombre}")
    @Operation(summary = "Eliminar una categoría", description = "Solo Administrador. No se puede eliminar si tiene productos.")
    @ApiResponse(responseCode = "204", description = "Eliminada")
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "Tiene productos asociados", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<Void> eliminar(@PathVariable String nombre) {
        servicio.eliminar(nombre);
        return ResponseEntity.noContent().build();
    }
}
