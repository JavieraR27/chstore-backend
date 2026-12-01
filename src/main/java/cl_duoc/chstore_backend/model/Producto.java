package cl_duoc.chstore_backend.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tabla PRODUCTO: artículo del catálogo. Pertenece a una CATEGORIA. */
@Entity
@Table(name = "producto")
@Getter
@Setter
@NoArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código visible del producto (ej. VES-001); identifica al producto en la API. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    /** Precio en pesos chilenos (sin decimales). */
    @Column(nullable = false)
    private Integer precio;

    /** Porcentaje de oferta (0 a 90). */
    @Column(nullable = false)
    private Integer descuento = 0;

    @Column(nullable = false)
    private Integer stock = 0;

    /** En o bajo este nivel el producto aparece como crítico en el panel. */
    @Column(name = "stock_critico", nullable = false)
    private Integer stockCritico = 0;

    @Column(length = 100)
    private String atributos;

    @Column(length = 500)
    private String imagen;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "producto_galeria", joinColumns = @JoinColumn(name = "producto_id"))
    @OrderColumn(name = "posicion")
    @Column(name = "url", length = 500)
    private List<String> galeria = new ArrayList<>();

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    /**
     * Bloqueo optimista: si dos compras modifican el stock al mismo tiempo,
     * la segunda falla (409) en vez de sobrescribir el valor de la primera.
     */
    @Version
    private Long version;

    /** Precio unitario con la oferta aplicada (misma fórmula que el frontend). */
    public int precioFinal() {
        int porcentaje = descuento == null ? 0 : descuento;
        return Math.round(precio * (100 - porcentaje) / 100f);
    }

    public boolean esCritico() {
        return stock <= stockCritico;
    }
}
