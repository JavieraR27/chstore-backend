package cl_duoc.chstore_backend.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import cl_duoc.chstore_backend.model.RefreshToken;
import cl_duoc.chstore_backend.model.Usuario;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    /** Cierra todas las sesiones de un usuario. */
    @Modifying
    @Query("delete from RefreshToken r where r.usuario = :usuario")
    int deleteByUsuario(Usuario usuario);

    @Modifying
    @Query("delete from RefreshToken r where r.expira < :ahora")
    int deleteVencidos(Instant ahora);
}
