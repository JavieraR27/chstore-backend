package cl_duoc.chstore_backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl_duoc.chstore_backend.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    Optional<Categoria> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);
}
