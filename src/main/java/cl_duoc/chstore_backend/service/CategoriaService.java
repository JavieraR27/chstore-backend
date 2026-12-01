package cl_duoc.chstore_backend.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl_duoc.chstore_backend.dto.CategoriaDto;
import cl_duoc.chstore_backend.exception.ErrorNegocio;
import cl_duoc.chstore_backend.model.Categoria;
import cl_duoc.chstore_backend.repository.CategoriaRepository;
import cl_duoc.chstore_backend.repository.ProductoRepository;

/**
 * Reglas de negocio de las categorías:
 * - El nombre es obligatorio y único (sin distinguir mayúsculas).
 * - No se puede eliminar una categoría que tiene productos.
 */
@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDto> listar() {
        return categorias.findAll(Sort.by("id")).stream().map(CategoriaDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDto obtener(String nombre) {
        return CategoriaDto.desde(buscar(nombre));
    }

    public CategoriaDto crear(CategoriaDto datos) {
        String nombre = Validaciones.requerido(datos.nombre(), "nombre", "nombre");
        if (categorias.existsByNombreIgnoreCase(nombre)) {
            throw ErrorNegocio.conflicto("Ya existe la categoría \"" + nombre + "\".", "nombre");
        }
        return CategoriaDto.desde(categorias.save(new Categoria(nombre, Validaciones.opcional(datos.descripcion()))));
    }

    public CategoriaDto actualizar(String nombreActual, CategoriaDto cambios) {
        Categoria categoria = buscar(nombreActual);
        if (cambios.nombre() != null) {
            String nuevo = Validaciones.requerido(cambios.nombre(), "nombre", "nombre");
            boolean cambia = !nuevo.equalsIgnoreCase(categoria.getNombre());
            if (cambia && categorias.existsByNombreIgnoreCase(nuevo)) {
                throw ErrorNegocio.conflicto("Ya existe la categoría \"" + nuevo + "\".", "nombre");
            }
            categoria.setNombre(nuevo);
        }
        if (cambios.descripcion() != null) categoria.setDescripcion(Validaciones.opcional(cambios.descripcion()));
        return CategoriaDto.desde(categoria);
    }

    public void eliminar(String nombre) {
        Categoria categoria = buscar(nombre);
        if (productos.existsByCategoria(categoria)) {
            throw ErrorNegocio.conflicto("No se puede eliminar la categoría \"" + categoria.getNombre()
                    + "\" porque tiene productos asociados.", null);
        }
        categorias.delete(categoria);
    }

    /** Busca una categoría por nombre; la usan también los productos. */
    @Transactional(readOnly = true)
    public Categoria buscar(String nombre) {
        return categorias.findByNombreIgnoreCase(nombre == null ? "" : nombre.trim())
                .orElseThrow(() -> ErrorNegocio.noEncontrado("La categoría \"" + nombre + "\" no existe."));
    }
}
