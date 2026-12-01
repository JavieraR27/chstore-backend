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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl_duoc.chstore_backend.dto.ErrorDto;
import cl_duoc.chstore_backend.dto.ProductoDto;
import cl_duoc.chstore_backend.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catálogo: lectura pública; crear, editar y eliminar solo Administrador")
public class ProductoController {

    private final ProductoService servicio;

    public ProductoController(ProductoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Listar productos", description = "Opcionalmente filtra por nombre de categoría.")
    public List<ProductoDto> listar(@Parameter(description = "Nombre de la categoría", example = "Vestidos")
            @RequestParam(required = false) String categoria) {
        return servicio.listar(categoria);
    }

    @GetMapping("/ofertas")
    @SecurityRequirements
    @Operation(summary = "Productos con oferta vigente (descuento mayor a 0)")
    public List<ProductoDto> ofertas() {
        return servicio.ofertas();
    }

    @GetMapping("/criticos")
    @SecurityRequirements
    @Operation(summary = "Productos con stock crítico", description = "Stock igual o menor a su stock crítico (incluye agotados).")
    public List<ProductoDto> criticos() {
        return servicio.criticos();
    }

    @GetMapping("/{codigo}")
    @SecurityRequirements
    @Operation(summary = "Obtener un producto por código")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ProductoDto obtener(@Parameter(example = "VES-001") @PathVariable String codigo) {
        return servicio.obtener(codigo);
    }

    @PostMapping
    @Operation(summary = "Crear un producto",
            description = "Solo Administrador. Obligatorios: código (único), nombre, precio, stock y categoría existente.")
    @ApiResponse(responseCode = "201", description = "Creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o categoría inexistente", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "Código repetido", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<ProductoDto> crear(@Valid @RequestBody ProductoDto datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(datos));
    }

    @PutMapping("/{codigo}")
    @Operation(summary = "Actualizar un producto", description = "Solo Administrador. Cambia solo los campos enviados.")
    @ApiResponse(responseCode = "200", description = "Actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "El nuevo código ya está en uso", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ProductoDto actualizar(@Parameter(example = "VES-001") @PathVariable String codigo, @Valid @RequestBody ProductoDto cambios) {
        return servicio.actualizar(codigo, cambios);
    }

    @DeleteMapping("/{codigo}")
    @Operation(summary = "Eliminar un producto",
            description = "Solo Administrador. Las boletas que lo incluían conservan su copia del detalle.")
    @ApiResponse(responseCode = "204", description = "Eliminado")
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<Void> eliminar(@PathVariable String codigo) {
        servicio.eliminar(codigo);
        return ResponseEntity.noContent().build();
    }
}
