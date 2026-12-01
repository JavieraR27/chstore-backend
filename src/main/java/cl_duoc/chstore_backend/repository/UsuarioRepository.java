package cl_duoc.chstore_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl_duoc.chstore_backend.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByRunIgnoreCase(String run);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByRunIgnoreCase(String run);

    boolean existsByCorreoIgnoreCase(String correo);

    List<Usuario> findAllByOrderByIdAsc();
}
