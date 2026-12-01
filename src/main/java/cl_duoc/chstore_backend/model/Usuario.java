package cl_duoc.chstore_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tabla USUARIO: cuentas del sistema con su perfil (rol). */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** RUN sin puntos ni guion (ej. 19011029K); identifica al usuario en la API. */
    @Column(nullable = false, unique = true, length = 9)
    private String run;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellidos;

    /** Se guarda en minúsculas para que el correo no distinga mayúsculas. */
    @Column(nullable = false, unique = true, length = 100)
    private String correo;

    /** Hash BCrypt de la contraseña; nunca sale por la API. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol = Rol.Cliente;

    @Column(length = 10)
    private String region;

    @Column(length = 60)
    private String comuna;

    @Column(length = 300)
    private String direccion;

    @Column(length = 20)
    private String telefono;

    /** Fecha en formato AAAA-MM-DD (opcional). */
    @Column(name = "fecha_nacimiento", length = 10)
    private String fechaNacimiento;

    /**
     * Identificador del refresh token vigente. Cambia al renovar o cerrar sesión,
     * así un refresh token ya usado o de una sesión cerrada deja de servir.
     */
    @Column(name = "refresh_jti", length = 36)
    private String refreshJti;
}
