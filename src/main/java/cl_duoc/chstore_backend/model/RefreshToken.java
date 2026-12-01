package cl_duoc.chstore_backend.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tabla de apoyo para la seguridad (no es parte del modelo de negocio):
 * guarda los refresh tokens vigentes, uno por sesión abierta.
 * - Al renovar, el token usado se borra y se emite otro (rotación): cada refresh token sirve una sola vez.
 * - Al cerrar sesión se borra, así ese refresh token deja de servir aunque no haya vencido.
 * - Al cambiar la contraseña o eliminar la cuenta se borran todas las sesiones del usuario.
 */
@Entity
@Table(name = "refresh_token")
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    /** Identificador (jti) que va dentro del JWT de renovación. */
    @Id
    @Column(length = 36)
    private String id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private Instant expira;

    public RefreshToken(String id, Usuario usuario, Instant expira) {
        this.id = id;
        this.usuario = usuario;
        this.expira = expira;
    }
}
