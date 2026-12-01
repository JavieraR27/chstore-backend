package cl_duoc.chstore_backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import cl_duoc.chstore_backend.PruebaIntegracion;

@DisplayName("CRUD de productos y categorías")
class CatalogoIntegracionTest extends PruebaIntegracion {

    private Map<String, Object> productoNuevo() {
        return new HashMap<>(Map.of("codigo", "BLU-010", "nombre", "Blusa Lino", "descripcion", "Blusa de lino",
                "precio", 12990, "stock", 8, "stockCritico", 2, "descuento", 15, "categoria", "Blusas"));
    }

    @Test
    void cicloCompletoDeUnProducto() throws Exception {
        // Crear
        enviar("POST", "/productos", productoNuevo(), ADMIN)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("BLU-010"))
                .andExpect(jsonPath("$.categoria").value("Blusas"))
                .andExpect(jsonPath("$.atributos").value("Blusas"))
                .andExpect(jsonPath("$.imagen").value("/img/logo-chstore.png"));
        // Leer
        enviar("GET", "/productos/blu-010", null, null).andExpect(status().isOk()).andExpect(jsonPath("$.precio").value(12990));
        // Actualizar solo algunos campos
        enviar("PUT", "/productos/BLU-010", Map.of("precio", 9990, "categoria", "Vestidos"), ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(9990))
                .andExpect(jsonPath("$.categoria").value("Vestidos"))
                .andExpect(jsonPath("$.nombre").value("Blusa Lino"));
        // Eliminar
        enviar("DELETE", "/productos/BLU-010", null, ADMIN).andExpect(status().isNoContent());
        enviar("GET", "/productos/BLU-010", null, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exito").value(false));
    }

    @Test
    void codigoRepetidoResponde409() throws Exception {
        Map<String, Object> datos = productoNuevo();
        datos.put("codigo", "ves-001");
        enviar("POST", "/productos", datos, ADMIN).andExpect(status().isConflict()).andExpect(jsonPath("$.campo").value("codigo"));
    }

    @Test
    void validaCamposDelProducto() throws Exception {
        Map<String, Object> descuentoAlto = productoNuevo();
        descuentoAlto.put("descuento", 95);
        enviar("POST", "/productos", descuentoAlto, ADMIN)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("descuento"));

        Map<String, Object> precioNegativo = productoNuevo();
        precioNegativo.put("precio", -1);
        enviar("POST", "/productos", precioNegativo, ADMIN)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("precio"));

        Map<String, Object> sinNombre = productoNuevo();
        sinNombre.remove("nombre");
        enviar("POST", "/productos", sinNombre, ADMIN)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("nombre"));

        Map<String, Object> categoriaInexistente = productoNuevo();
        categoriaInexistente.put("categoria", "Zapatos");
        enviar("POST", "/productos", categoriaInexistente, ADMIN)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("categoria"));
    }

    @Test
    void filtrosDeCatalogo() throws Exception {
        enviar("GET", "/productos?categoria=Vestidos", null, null).andExpect(jsonPath("$", hasSize(2)));
        enviar("GET", "/productos?categoria=Blusas", null, null).andExpect(jsonPath("$", hasSize(0)));
        // VES-001 tiene 10 % de descuento
        enviar("GET", "/productos/ofertas", null, null).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].codigo").value("VES-001"));
        // VES-002: stock 1 con crítico 2
        enviar("GET", "/productos/criticos", null, null).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].codigo").value("VES-002"));
    }

    @Test
    void cicloCompletoDeUnaCategoria() throws Exception {
        enviar("POST", "/categorias", Map.of("nombre", "Faldas", "descripcion", "Faldas cortas"), ADMIN)
                .andExpect(status().isCreated());
        enviar("POST", "/categorias", Map.of("nombre", "faldas"), ADMIN).andExpect(status().isConflict());
        enviar("PUT", "/categorias/Faldas", Map.of("nombre", "Faldas y Shorts"), ADMIN)
                .andExpect(status().isOk()).andExpect(jsonPath("$.descripcion").value("Faldas cortas"));
        enviar("GET", "/categorias/Faldas y Shorts", null, null).andExpect(status().isOk());
        enviar("DELETE", "/categorias/Faldas y Shorts", null, ADMIN).andExpect(status().isNoContent());
        enviar("GET", "/categorias", null, null).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void renombrarUnaCategoriaMantieneSusProductos() throws Exception {
        enviar("PUT", "/categorias/Vestidos", Map.of("nombre", "Vestidos de verano"), ADMIN).andExpect(status().isOk());
        enviar("GET", "/productos/VES-001", null, null).andExpect(jsonPath("$.categoria").value("Vestidos de verano"));
    }

    @Test
    void noSeEliminaUnaCategoriaConProductos() throws Exception {
        enviar("DELETE", "/categorias/Vestidos", null, ADMIN).andExpect(status().isConflict());
        assertThat(categorias.existsByNombreIgnoreCase("Vestidos")).isTrue();
    }

    @Test
    void eliminarUnProductoConservaLasBoletasQueLoIncluian() throws Exception {
        String numero = leer(enviar("POST", "/boletas", Map.of("cliente", "C", "estado", "Pendiente de despacho",
                "items", List.of(Map.of("codigo", "VES-001", "cantidad", 1))), null)).get("numero").asText();
        enviar("DELETE", "/productos/VES-001", null, ADMIN).andExpect(status().isNoContent());
        enviar("GET", "/boletas/" + numero, null, ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].codigo").value("VES-001"))
                .andExpect(jsonPath("$.items[0].nombre").value("Vestido Negro"));
    }

    @Test
    void jsonMalFormadoResponde400() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(API + "/categorias")
                .header("Authorization", "Bearer " + token(ADMIN))
                .contentType("application/json").content("{nombre:"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.exito").value(false));
    }
}
