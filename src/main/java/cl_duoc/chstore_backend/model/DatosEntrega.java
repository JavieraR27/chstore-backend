package cl_duoc.chstore_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Dirección de despacho de una boleta (se guarda en columnas de la tabla BOLETA). */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DatosEntrega {

    @Column(name = "entrega_calle", length = 300)
    private String calle;

    @Column(name = "entrega_departamento", length = 50)
    private String departamento;

    @Column(name = "entrega_region", length = 10)
    private String region;

    @Column(name = "entrega_comuna", length = 60)
    private String comuna;

    @Column(name = "entrega_indicaciones", length = 500)
    private String indicaciones;
}
