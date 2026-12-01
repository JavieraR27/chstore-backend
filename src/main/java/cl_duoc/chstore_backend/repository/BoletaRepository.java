package cl_duoc.chstore_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import cl_duoc.chstore_backend.model.Boleta;
import cl_duoc.chstore_backend.model.Usuario;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    /** Las más recientes primero, con sus detalles cargados en la misma consulta. */
    @EntityGraph(attributePaths = "detalles")
    List<Boleta> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "detalles")
    Optional<Boleta> findByNumeroIgnoreCase(String numero);

    @EntityGraph(attributePaths = "detalles")
    List<Boleta> findByCorreoIgnoreCaseOrderByIdDesc(String correo);

    boolean existsByNumeroIgnoreCase(String numero);

    List<Boleta> findByUsuario(Usuario usuario);
}
