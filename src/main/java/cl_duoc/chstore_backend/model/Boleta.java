package cl_duoc.chstore_backend.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tabla BOLETA: una compra (orden). Puede estar asociada a un USUARIO registrado
 * o ser de un cliente invitado (relación opcional, línea punteada del modelo).
 * Sus líneas están en DETALLE_BOLETA.
 */
@Entity
@Table(name = "boleta")
@Getter
@Setter
@NoArgsConstructor
public class Boleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número o código de seguimiento (ej. CH-8A3X1Z); identifica la boleta en la API. */
    @Column(nullable = false, unique = true, length = 20)
    private String numero;

    @Column(nullable = false)
    private LocalDate fecha;

    /** Nombre del comprador tal como lo ingresó en el checkout. */
    @Column(length = 150)
    private String cliente;

    @Column(length = 100)
    private String correo;

    /** Unidades totales compradas. */
    @Column(name = "cantidad_productos", nullable = false)
    private Integer cantidadProductos = 0;

    @Column(nullable = false)
    private Integer subtotal = 0;

    @Column(nullable = false)
    private Integer descuento = 0;

    @Column(nullable = false)
    private Integer total = 0;

    @Column(length = 20)
    private String cupon;

    @Column(nullable = false, length = 30)
    private EstadoBoleta estado;

    @Embedded
    private DatosEntrega datosEntrega;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToMany(mappedBy = "boleta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DetalleBoleta> detalles = new ArrayList<>();

    public void agregarDetalle(DetalleBoleta detalle) {
        detalle.setBoleta(this);
        detalles.add(detalle);
    }
}
