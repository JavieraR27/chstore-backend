package cl_duoc.chstore_backend.service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl_duoc.chstore_backend.dto.ActualizarBoletaRequest;
import cl_duoc.chstore_backend.dto.BoletaDto;
import cl_duoc.chstore_backend.dto.BoletaRequest;
import cl_duoc.chstore_backend.dto.BoletaRequest.ItemRequest;
import cl_duoc.chstore_backend.exception.ErrorNegocio;
import cl_duoc.chstore_backend.model.Boleta;
import cl_duoc.chstore_backend.model.DatosEntrega;
import cl_duoc.chstore_backend.model.DetalleBoleta;
import cl_duoc.chstore_backend.model.EstadoBoleta;
import cl_duoc.chstore_backend.model.Producto;
import cl_duoc.chstore_backend.repository.BoletaRepository;
import cl_duoc.chstore_backend.repository.UsuarioRepository;
import cl_duoc.chstore_backend.security.UsuarioAutenticado;

/**
 * Reglas de negocio de las compras (boletas):
 * - Los precios y el total se calculan en el servidor con el catálogo vigente
 *   (precio con oferta x cantidad, menos el cupón); no se confía en lo que envía el navegador.
 * - Una compra con pago aprobado descuenta el stock en la misma transacción;
 *   si no hay stock suficiente se rechaza completa (409) y no se guarda nada.
 * - Una compra con pago rechazado se registra sin tocar el stock.
 * - El cliente solo puede registrar compras aprobadas o rechazadas; los demás
 *   estados los asigna el personal.
 * - Solo las órdenes pagadas pueden avanzar de estado (preparación, despacho, entrega).
 * - Al eliminar una orden que aún no se despacha, sus unidades vuelven al stock.
 */
@Service
@Transactional
public class BoletaService {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final String CARACTERES_CODIGO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final Set<EstadoBoleta> ESTADOS_DE_PAGO = EnumSet.of(EstadoBoleta.PENDIENTE_DESPACHO, EstadoBoleta.PAGO_RECHAZADO);
    private static final Set<EstadoBoleta> SIN_DESPACHAR = EnumSet.of(EstadoBoleta.PENDIENTE_DESPACHO, EstadoBoleta.EN_PREPARACION);

    private final BoletaRepository boletas;
    private final UsuarioRepository usuarios;
    private final ProductoService productos;
    private final SecureRandom aleatorio = new SecureRandom();

    public BoletaService(BoletaRepository boletas, UsuarioRepository usuarios, ProductoService productos) {
        this.boletas = boletas;
        this.usuarios = usuarios;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<BoletaDto> listar() {
        return boletas.findAllByOrderByIdDesc().stream().map(BoletaDto::desde).toList();
    }

    /** Compras hechas con el correo del usuario que consulta ("Mis compras"). */
    @Transactional(readOnly = true)
    public List<BoletaDto> listarDe(UsuarioAutenticado actor) {
        return boletas.findByCorreoIgnoreCaseOrderByIdDesc(actor.correo()).stream().map(BoletaDto::desde).toList();
    }

    /** El personal ve cualquier boleta; un cliente, solo las suyas. */
    @Transactional(readOnly = true)
    public BoletaDto obtener(String numero, UsuarioAutenticado actor) {
        Boleta boleta = buscar(numero);
        boolean esSuya = boleta.getCorreo() != null && boleta.getCorreo().equalsIgnoreCase(actor.correo());
        if (!actor.esPersonal() && !esSuya) throw ErrorNegocio.prohibido("Solo puedes ver tus propias compras.");
        return BoletaDto.desde(boleta);
    }

    /** Registra una compra. El actor es null si compra un invitado. */
    public BoletaDto crear(BoletaRequest datos, UsuarioAutenticado actor) {
        EstadoBoleta estado = estado(datos.estado());
        boolean personal = actor != null && actor.esPersonal();
        if (!personal && !ESTADOS_DE_PAGO.contains(estado)) {
            throw ErrorNegocio.invalido("Estado de orden no permitido.", "estado");
        }

        Boleta boleta = new Boleta();
        boleta.setNumero(numero(datos.numero()));
        boleta.setFecha(LocalDate.now(ZONA));
        boleta.setCliente(datos.cliente().trim());
        boleta.setEstado(estado);
        if (datos.datosEntrega() != null) {
            var d = datos.datosEntrega();
            boleta.setDatosEntrega(new DatosEntrega(Validaciones.opcional(d.calle()), Validaciones.opcional(d.departamento()),
                    Validaciones.opcional(d.region()), Validaciones.opcional(d.comuna()), Validaciones.opcional(d.indicaciones())));
        }

        String correo = Validaciones.correoOpcional(datos.correo());
        if (actor != null) {
            if (correo == null) correo = actor.correo();
            usuarios.findById(actor.id()).ifPresent(boleta::setUsuario);
        }
        boleta.setCorreo(correo);

        // Detalle con precios del catálogo; las cantidades de un mismo producto (distintas tallas) se suman para el stock
        Map<Producto, Integer> unidadesPorProducto = new LinkedHashMap<>();
        int subtotal = 0;
        int unidades = 0;
        for (ItemRequest item : datos.items()) {
            Producto producto = productoDeItem(item.codigo());
            int precio = producto.precioFinal();
            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setProducto(producto);
            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setImagen(producto.getImagen());
            detalle.setTalla(Validaciones.opcional(item.talla()));
            detalle.setCantidad(item.cantidad());
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(precio * item.cantidad());
            boleta.agregarDetalle(detalle);
            subtotal += detalle.getSubtotal();
            unidades += item.cantidad();
            unidadesPorProducto.merge(producto, item.cantidad(), Integer::sum);
        }

        if (estado.esVenta()) {
            unidadesPorProducto.forEach((producto, cantidad) -> {
                if (producto.getStock() < cantidad) {
                    throw ErrorNegocio.conflicto("No hay stock suficiente de \"" + producto.getNombre()
                            + "\": quedan " + producto.getStock() + " unidades.", "items");
                }
            });
            unidadesPorProducto.forEach((producto, cantidad) -> producto.setStock(producto.getStock() - cantidad));
        }

        int descuento = 0;
        String cupon = Validaciones.opcional(datos.cupon());
        if (cupon != null) {
            int porcentaje = Cupones.porcentaje(cupon)
                    .orElseThrow(() -> ErrorNegocio.invalido("El cupón ingresado no es válido.", "cupon"));
            descuento = Math.round(subtotal * porcentaje / 100f);
            cupon = cupon.toUpperCase(Locale.ROOT);
        }
        boleta.setCupon(cupon);
        boleta.setSubtotal(subtotal);
        boleta.setDescuento(descuento);
        boleta.setTotal(subtotal - descuento);
        boleta.setCantidadProductos(unidades);
        return BoletaDto.desde(boletas.save(boleta));
    }

    /** Cambia el estado de una orden pagada. */
    public BoletaDto actualizarEstado(String numero, ActualizarBoletaRequest cambio) {
        Boleta boleta = buscar(numero);
        EstadoBoleta nuevo = estado(cambio.estado());
        if (!boleta.getEstado().esVenta()) {
            throw ErrorNegocio.conflicto("La orden \"" + boleta.getNumero() + "\" está en \""
                    + boleta.getEstado().getTexto() + "\" y no puede cambiar de estado.", "estado");
        }
        if (!nuevo.esVenta()) {
            throw ErrorNegocio.invalido("Una orden pagada solo puede pasar a Pendiente de despacho, En preparación, Despachada o Entregada.", "estado");
        }
        boleta.setEstado(nuevo);
        return BoletaDto.desde(boleta);
    }

    public void eliminar(String numero) {
        Boleta boleta = buscar(numero);
        if (SIN_DESPACHAR.contains(boleta.getEstado())) {
            boleta.getDetalles().stream()
                    .filter(d -> d.getProducto() != null)
                    .forEach(d -> d.getProducto().setStock(d.getProducto().getStock() + d.getCantidad()));
        }
        boletas.delete(boleta);
    }

    @Transactional(readOnly = true)
    public Boleta buscar(String numero) {
        return boletas.findByNumeroIgnoreCase(numero == null ? "" : numero.trim())
                .orElseThrow(() -> ErrorNegocio.noEncontrado("La orden \"" + numero + "\" no existe."));
    }

    private Producto productoDeItem(String codigo) {
        try {
            return productos.buscar(codigo);
        } catch (ErrorNegocio e) {
            throw ErrorNegocio.invalido("El producto \"" + codigo + "\" no existe en el catálogo.", "items");
        }
    }

    private static EstadoBoleta estado(String texto) {
        return EstadoBoleta.desdeTexto(texto)
                .orElseThrow(() -> ErrorNegocio.invalido("El estado \"" + texto + "\" no es válido.", "estado"));
    }

    /** Usa el código que envía el frontend si es válido y libre; si no viene, genera uno (ej. CH-8A3X1Z). */
    private String numero(String propuesto) {
        String numero = Validaciones.opcional(propuesto);
        if (numero != null) {
            numero = numero.toUpperCase(Locale.ROOT);
            if (!numero.matches("^[A-Z0-9-]{3,20}$")) {
                throw ErrorNegocio.invalido("El número de orden solo puede tener letras, números y guiones.", "numero");
            }
            if (boletas.existsByNumeroIgnoreCase(numero)) {
                throw ErrorNegocio.conflicto("Ya existe una orden con el número \"" + numero + "\".", "numero");
            }
            return numero;
        }
        do {
            StringBuilder codigo = new StringBuilder("CH-");
            for (int i = 0; i < 6; i++) codigo.append(CARACTERES_CODIGO.charAt(aleatorio.nextInt(CARACTERES_CODIGO.length())));
            numero = codigo.toString();
        } while (boletas.existsByNumeroIgnoreCase(numero));
        return numero;
    }
}
