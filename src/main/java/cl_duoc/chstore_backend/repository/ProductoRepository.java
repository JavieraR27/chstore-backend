package cl_duoc.chstore_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cl_duoc.chstore_backend.model.Categoria;
import cl_duoc.chstore_backend.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    List<Producto> findAllByOrderByIdAsc();

    List<Producto> findByCategoriaNombreIgnoreCaseOrderByIdAsc(String categoria);

    List<Producto> findByDescuentoGreaterThanOrderByIdAsc(int descuento);

    @Query("select p from Producto p where p.stock <= p.stockCritico order by p.stock asc")
    List<Producto> findCriticos();

    boolean existsByCategoria(Categoria categoria);
}
