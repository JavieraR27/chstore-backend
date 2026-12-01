package cl_duoc.chstore_backend.dto;

import java.time.LocalDate;
import java.util.List;

import cl_duoc.chstore_backend.model.Boleta;
import cl_duoc.chstore_backend.model.DatosEntrega;
import cl_duoc.chstore_backend.model.DetalleBoleta;
import io.swagger.v3.oas.annotations.media.Schema;

/** Boleta (orden de compra) con su detalle, tal como la recibe el frontend. */
@Schema(name = "Boleta")
public record BoletaDto(
        @Schema(description = "Número o código de seguimiento", example = "CH-8A3X1Z") String numero,
        @Schema(example = "Cliente Demo") String cliente,
        @Schema(example = "cliente@gmail.com") String correo,
        @Schema(example = "2026-11-30") LocalDate fecha,
        @Schema(description = "Unidades totales", example = "3") int productos,
        @Schema(example = "80000") int subtotal,
        @Schema(example = "8000") int descuento,
        @Schema(example = "72000") int total,
        @Schema(example = "CHSTORE10") String cupon,
        @Schema(example = "Pendiente de despacho") String estado,
        DatosEntregaDto datosEntrega,
        List<ItemDto> items) {

    @Schema(name = "DatosEntrega")
    public record DatosEntregaDto(String calle, String departamento, String region, String comuna, String indicaciones) {

        static DatosEntregaDto desde(DatosEntrega d) {
            return d == null ? null
                    : new DatosEntregaDto(d.getCalle(), d.getDepartamento(), d.getRegion(), d.getComuna(), d.getIndicaciones());
        }
    }

    @Schema(name = "ItemBoleta")
    public record ItemDto(
            @Schema(example = "VES-001") String codigo,
            @Schema(example = "Vestido Largo Tropic Negro") String nombre,
            @Schema(description = "Precio unitario cobrado", example = "20000") int precio,
            String imagen,
            @Schema(example = "M") String talla,
            @Schema(example = "2") int cantidad,
            @Schema(example = "40000") int subtotal) {

        static ItemDto desde(DetalleBoleta d) {
            return new ItemDto(d.getCodigoProducto(), d.getNombreProducto(), d.getPrecioUnitario(), d.getImagen(),
                    d.getTalla(), d.getCantidad(), d.getSubtotal());
        }
    }

    public static BoletaDto desde(Boleta b) {
        return new BoletaDto(b.getNumero(), b.getCliente(), b.getCorreo(), b.getFecha(), b.getCantidadProductos(),
                b.getSubtotal(), b.getDescuento(), b.getTotal(), b.getCupon(), b.getEstado().getTexto(),
                DatosEntregaDto.desde(b.getDatosEntrega()),
                b.getDetalles().stream().map(ItemDto::desde).toList());
    }
}
