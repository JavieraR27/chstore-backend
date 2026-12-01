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

import cl_duoc.chstore_backend.dto.ActualizarBoletaRequest;
import cl_duoc.chstore_backend.dto.BoletaDto;
import cl_duoc.chstore_backend.dto.BoletaRequest;
import cl_duoc.chstore_backend.dto.ErrorDto;
import cl_duoc.chstore_backend.security.UsuarioAutenticado;
import cl_duoc.chstore_backend.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas", description = "Órdenes de compra. Cualquiera puede comprar; Administrador y Vendedor ven las órdenes; solo el Administrador las modifica.")
public class BoletaController {

    private final BoletaService servicio;

    public BoletaController(BoletaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Listar órdenes", description = "Administrador y Vendedor. Las más recientes primero.")
    @ApiResponse(responseCode = "200", description = "Listado")
    @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil es Cliente", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public List<BoletaDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/mias")
    @Operation(summary = "Mis compras", description = "Compras hechas con el correo de la cuenta en sesión.")
    @ApiResponse(responseCode = "200", description = "Listado")
    @ApiResponse(responseCode = "401", description = "Sin sesión", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public List<BoletaDto> mias(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        return servicio.listarDe(actor);
    }

    @GetMapping("/{numero}")
    @Operation(summary = "Detalle de una orden", description = "Administrador y Vendedor ven cualquiera; un cliente, solo las suyas.")
    @ApiResponse(responseCode = "200", description = "Orden encontrada")
    @ApiResponse(responseCode = "403", description = "No es una compra suya", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public BoletaDto obtener(@Parameter(example = "ORD-1001") @PathVariable String numero,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        return servicio.obtener(numero, actor);
    }

    @PostMapping
    @Operation(summary = "Registrar una compra",
            description = "Pública (invitados incluidos). El servidor recalcula precios, cupón y total con el catálogo. "
                    + "Con estado 'Pendiente de despacho' (pago aprobado) descuenta el stock; con 'Pago rechazado' no.")
    @ApiResponse(responseCode = "201", description = "Compra registrada; la respuesta incluye el número de seguimiento y el total calculado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, producto inexistente o cupón no válido", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "Stock insuficiente o número de orden repetido", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<BoletaDto> crear(@Valid @RequestBody BoletaRequest datos,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado actor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(datos, actor));
    }

    @PutMapping("/{numero}")
    @Operation(summary = "Cambiar el estado de una orden",
            description = "Solo Administrador. Solo las órdenes pagadas avanzan (Pendiente de despacho, En preparación, Despachada, Entregada).")
    @ApiResponse(responseCode = "200", description = "Estado actualizado")
    @ApiResponse(responseCode = "400", description = "Estado inválido", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "409", description = "La orden no fue pagada", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public BoletaDto actualizar(@Parameter(example = "ORD-1003") @PathVariable String numero, @Valid @RequestBody ActualizarBoletaRequest cambio) {
        return servicio.actualizarEstado(numero, cambio);
    }

    @DeleteMapping("/{numero}")
    @Operation(summary = "Eliminar una orden", description = "Solo Administrador. Si aún no se despachaba, sus unidades vuelven al stock.")
    @ApiResponse(responseCode = "204", description = "Eliminada")
    @ApiResponse(responseCode = "403", description = "El perfil no es Administrador", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    @ApiResponse(responseCode = "404", description = "No existe", content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public ResponseEntity<Void> eliminar(@PathVariable String numero) {
        servicio.eliminar(numero);
        return ResponseEntity.noContent().build();
    }
}
