package cl_duoc.chstore_backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl_duoc.chstore_backend.dto.ProductoDto;
import cl_duoc.chstore_backend.exception.ErrorNegocio;
import cl_duoc.chstore_backend.model.Categoria;
import cl_duoc.chstore_backend.model.Producto;
import cl_duoc.chstore_backend.repository.DetalleBoletaRepository;
import cl_duoc.chstore_backend.repository.ProductoRepository;

/**
 * Reglas de negocio del catálogo:
 * - El código es obligatorio y único; la categoría debe existir.
 * - Precio y stock no pueden ser negativos; el descuento va de 0 a 90 %.
 * - Un producto es crítico cuando su stock está en o bajo el stock crítico.
 * - Al eliminar un producto, las boletas que lo incluían conservan su copia del detalle.
 */
@Service
@Transactional
public class ProductoService {

    static final String IMAGEN_POR_DEFECTO = "/img/logo-chstore.png";

    private final ProductoRepository productos;
    private final DetalleBoletaRepository detalles;
    private final CategoriaService categorias;

    public ProductoService(ProductoRepository productos, DetalleBoletaRepository detalles, CategoriaService categorias) {
        this.productos = productos;
        this.detalles = detalles;
        this.categorias = categorias;
    }

    @Transactional(readOnly = true)
    public List<ProductoDto> listar(String categoria) {
        List<Producto> lista = categoria == null || categoria.isBlank() || categoria.equalsIgnoreCase("todas")
                ? productos.findAllByOrderByIdAsc()
                : productos.findByCategoriaNombreIgnoreCaseOrderByIdAsc(categoria.trim());
        return lista.stream().map(ProductoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoDto> ofertas() {
        return productos.findByDescuentoGreaterThanOrderByIdAsc(0).stream().map(ProductoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoDto> criticos() {
        return productos.findCriticos().stream().map(ProductoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public ProductoDto obtener(String codigo) {
        return ProductoDto.desde(buscar(codigo));
    }

    public ProductoDto crear(ProductoDto datos) {
        String codigo = Validaciones.requerido(datos.codigo(), "codigo", "código");
        if (productos.existsByCodigoIgnoreCase(codigo)) {
            throw ErrorNegocio.conflicto("Ya existe un producto con el código \"" + codigo + "\".", "codigo");
        }
        Producto producto = new Producto();
        producto.setCodigo(codigo);
        producto.setNombre(Validaciones.requerido(datos.nombre(), "nombre", "nombre"));
        producto.setDescripcion(Validaciones.opcional(datos.descripcion()));
        producto.setPrecio(Validaciones.requerido(datos.precio(), "precio", "precio"));
        producto.setStock(Validaciones.requerido(datos.stock(), "stock", "stock"));
        producto.setStockCritico(datos.stockCritico() == null ? 0 : datos.stockCritico());
        producto.setDescuento(datos.descuento() == null ? 0 : datos.descuento());
        Categoria categoria = categoriaExistente(Validaciones.requerido(datos.categoria(), "categoria", "categoría"));
        producto.setCategoria(categoria);
        String atributos = Validaciones.opcional(datos.atributos());
        producto.setAtributos(atributos != null ? atributos : categoria.getNombre());
        String imagen = Validaciones.opcional(datos.imagen());
        producto.setImagen(imagen != null ? imagen : IMAGEN_POR_DEFECTO);
        producto.setGaleria(datos.galeria() == null ? new ArrayList<>() : new ArrayList<>(datos.galeria()));
        return ProductoDto.desde(productos.save(producto));
    }

    /** Actualiza solo los campos enviados. */
    public ProductoDto actualizar(String codigoActual, ProductoDto cambios) {
        Producto producto = buscar(codigoActual);
        if (cambios.codigo() != null) {
            String nuevo = Validaciones.requerido(cambios.codigo(), "codigo", "código");
            if (!nuevo.equalsIgnoreCase(producto.getCodigo()) && productos.existsByCodigoIgnoreCase(nuevo)) {
                throw ErrorNegocio.conflicto("Ya existe un producto con el código \"" + nuevo + "\".", "codigo");
            }
            producto.setCodigo(nuevo);
        }
        if (cambios.nombre() != null) producto.setNombre(Validaciones.requerido(cambios.nombre(), "nombre", "nombre"));
        if (cambios.descripcion() != null) producto.setDescripcion(Validaciones.opcional(cambios.descripcion()));
        if (cambios.precio() != null) producto.setPrecio(cambios.precio());
        if (cambios.stock() != null) producto.setStock(cambios.stock());
        if (cambios.stockCritico() != null) producto.setStockCritico(cambios.stockCritico());
        if (cambios.descuento() != null) producto.setDescuento(cambios.descuento());
        if (cambios.categoria() != null) producto.setCategoria(categoriaExistente(cambios.categoria()));
        if (cambios.atributos() != null) producto.setAtributos(Validaciones.opcional(cambios.atributos()));
        if (cambios.imagen() != null) {
            String imagen = Validaciones.opcional(cambios.imagen());
            producto.setImagen(imagen != null ? imagen : IMAGEN_POR_DEFECTO);
        }
        if (cambios.galeria() != null) producto.setGaleria(new ArrayList<>(cambios.galeria()));
        return ProductoDto.desde(producto);
    }

    public void eliminar(String codigo) {
        Producto producto = buscar(codigo);
        detalles.desvincularProducto(producto);
        productos.delete(producto);
    }

    @Transactional(readOnly = true)
    public Producto buscar(String codigo) {
        return productos.findByCodigoIgnoreCase(codigo == null ? "" : codigo.trim())
                .orElseThrow(() -> ErrorNegocio.noEncontrado("El producto \"" + codigo + "\" no existe."));
    }

    private Categoria categoriaExistente(String nombre) {
        try {
            return categorias.buscar(nombre);
        } catch (ErrorNegocio e) {
            throw ErrorNegocio.invalido("La categoría \"" + nombre + "\" no existe.", "categoria");
        }
    }
}
