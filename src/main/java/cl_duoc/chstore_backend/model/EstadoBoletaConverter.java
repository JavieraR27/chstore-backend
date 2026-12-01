package cl_duoc.chstore_backend.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Guarda el estado en la columna con su texto legible (ej. "Pendiente de despacho"). */
@Converter(autoApply = true)
public class EstadoBoletaConverter implements AttributeConverter<EstadoBoleta, String> {

    @Override
    public String convertToDatabaseColumn(EstadoBoleta estado) {
        return estado == null ? null : estado.getTexto();
    }

    @Override
    public EstadoBoleta convertToEntityAttribute(String texto) {
        return texto == null ? null : EstadoBoleta.desdeTexto(texto).orElse(null);
    }
}
