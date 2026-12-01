package cl_duoc.chstore_backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import cl_duoc.chstore_backend.PruebaIntegracion;

@DisplayName("Compras (boletas): totales, stock y estados")
class BoletaIntegracionTest extends PruebaIntegracion {

    private Map<String, Object> compra(String estado, List<Map<String, Object>> items) {
        Map<String, Object> datos = new HashMap<>();
        datos.put("cliente", "Javiera Rojas");
        datos.put("correo", "javiera@duoc.cl");
        datos.put("estado", estado);
        datos.put("items", items);
        datos.put("datosEntrega", Map.of("calle", "Av. Siempre Viva 742", "region", "RM", "comuna", "Santiago"));
        return datos;
    }

    private int stock(String codigo) {
        return productos.findByCodigoIgnoreCase(codigo).orElseThrow().getStock();
    }

    @Test
    void compraAprobadaRecalculaElTotalYDescuentaStock() throws Exception {
        Map<String, Object> datos = compra("Pendiente de despacho", List.of(
                Map.of("codigo", "VES-001", "talla", "M", "cantidad", 2, "precio", 1),   // el precio enviado se ignora
                Map.of("codigo", "VES-001", "talla", "L", "cantidad", 1)));
        datos.put("cupon", "duoc15");
        datos.put("total", 1);

        enviar("POST", "/boletas", datos, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero", matchesPattern("^CH-[A-Z0-9]{6}$")))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].precio").value(18000))     // 20000 con 10 % de oferta
                .andExpect(jsonPath("$.productos").value(3))
                .andExpect(jsonPath("$.subtotal").value(54000))
                .andExpect(jsonPath("$.descuento").value(8100))            // 15 % de cupón
                .andExpect(jsonPath("$.total").value(45900))
                .andExpect(jsonPath("$.cupon").value("DUOC15"))
                .andExpect(jsonPath("$.datosEntrega.comuna").value("Santiago"));
        assertThat(stock("VES-001")).isEqualTo(2);
    }

    @Test
    void compraRechazadaNoTocaElStock() throws Exception {
        enviar("POST", "/boletas", compra("Pago rechazado", List.of(Map.of("codigo", "VES-001", "cantidad", 2))), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("Pago rechazado"));
        assertThat(stock("VES-001")).isEqualTo(5);
    }

    @Test
    void sinStockSuficienteNoSeGuardaNada() throws Exception {
        long antes = boletas.count();
        enviar("POST", "/boletas", compra("Pendiente de despacho", List.of(
                Map.of("codigo", "VES-001", "cantidad", 1),
                Map.of("codigo", "VES-002", "cantidad", 2))), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campo").value("items"));
        assertThat(boletas.count()).isEqualTo(antes);
        assertThat(stock("VES-001")).isEqualTo(5);
        assertThat(stock("VES-002")).isEqualTo(1);
    }

    @Test
    void rechazaProductoInexistenteCuponInvalidoYCarritoVacio() throws Exception {
        enviar("POST", "/boletas", compra("Pendiente de despacho", List.of(Map.of("codigo", "NO-EXISTE", "cantidad", 1))), null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("items"));

        Map<String, Object> conCupon = compra("Pendiente de despacho", List.of(Map.of("codigo", "VES-001", "cantidad", 1)));
        conCupon.put("cupon", "FALSO99");
        enviar("POST", "/boletas", conCupon, null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("cupon"));

        enviar("POST", "/boletas", compra("Pendiente de despacho", List.of()), null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("items"));

        enviar("POST", "/boletas", compra("Pendiente de despacho", List.of(Map.of("codigo", "VES-001", "cantidad", 0))), null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void unInvitadoNoPuedeElegirOtroEstadoQueElDelPago() throws Exception {
        enviar("POST", "/boletas", compra("Entregada", List.of(Map.of("codigo", "VES-001", "cantidad", 1))), null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campo").value("estado"));
    }

    @Test
    void respetaElNumeroDeSeguimientoDelFrontendSiEstaLibre() throws Exception {
        Map<String, Object> datos = compra("Pendiente de despacho", List.of(Map.of("codigo", "VES-001", "cantidad", 1)));
        datos.put("numero", "ch-abc123");
        enviar("POST", "/boletas", datos, null).andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value("CH-ABC123"));
        enviar("POST", "/boletas", datos, null).andExpect(status().isConflict()).andExpect(jsonPath("$.campo").value("numero"));
    }

    @Test
    void laCompraDeUnClienteApareceEnMisCompras() throws Exception {
        Map<String, Object> datos = compra("Pendiente de despacho", List.of(Map.of("codigo", "VES-001", "cantidad", 1)));
        datos.remove("correo"); // con sesión, se usa el correo de la cuenta
        String numero = leer(enviar("POST", "/boletas", datos, CLIENTE).andExpect(status().isCreated())).get("numero").asText();

        enviar("GET", "/boletas/mias", null, CLIENTE)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].numero").value(numero));   // la más reciente primero
        enviar("GET", "/boletas/mias", null, OTRO_CLIENTE).andExpect(jsonPath("$", hasSize(1)));
        assertThat(boletas.findByNumeroIgnoreCase(numero).orElseThrow().getUsuario()).isNotNull();
    }

    @Test
    void soloLasOrdenesPagadasAvanzanDeEstado() throws Exception {
        enviar("PUT", "/boletas/ORD-T1", Map.of("estado", "Despachada"), ADMIN)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("Despachada"));
        enviar("PUT", "/boletas/ORD-T2", Map.of("estado", "Despachada"), ADMIN).andExpect(status().isConflict());
        enviar("PUT", "/boletas/ORD-T1", Map.of("estado", "Pago rechazado"), ADMIN).andExpect(status().isBadRequest());
        enviar("PUT", "/boletas/ORD-T1", Map.of("estado", "Inventado"), ADMIN).andExpect(status().isBadRequest());
        enviar("PUT", "/boletas/NO-EXISTE", Map.of("estado", "Despachada"), ADMIN).andExpect(status().isNotFound());
    }

    @Test
    void eliminarUnaOrdenSinDespacharDevuelveElStock() throws Exception {
        String numero = leer(enviar("POST", "/boletas",
                compra("Pendiente de despacho", List.of(Map.of("codigo", "VES-001", "cantidad", 3))), null)).get("numero").asText();
        assertThat(stock("VES-001")).isEqualTo(2);
        enviar("DELETE", "/boletas/" + numero, null, ADMIN).andExpect(status().isNoContent());
        assertThat(stock("VES-001")).isEqualTo(5);
    }

    @Test
    void eliminarUnaOrdenDespachadaNoDevuelveStock() throws Exception {
        String numero = leer(enviar("POST", "/boletas",
                compra("Pendiente de despacho", List.of(Map.of("codigo", "VES-001", "cantidad", 3))), null)).get("numero").asText();
        enviar("PUT", "/boletas/" + numero, Map.of("estado", "Despachada"), ADMIN).andExpect(status().isOk());
        enviar("DELETE", "/boletas/" + numero, null, ADMIN).andExpect(status().isNoContent());
        assertThat(stock("VES-001")).isEqualTo(2);
    }
}
