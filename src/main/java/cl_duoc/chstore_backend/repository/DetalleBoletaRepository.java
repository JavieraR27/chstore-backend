package cl_duoc.chstore_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import cl_duoc.chstore_backend.model.DetalleBoleta;
import cl_duoc.chstore_backend.model.Producto;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {

    /** Al eliminar un producto, sus líneas de boleta conservan la copia pero pierden el vínculo. */
    @Modifying
    @Query("update DetalleBoleta d set d.producto = null where d.producto = :producto")
    int desvincularProducto(Producto producto);
}
