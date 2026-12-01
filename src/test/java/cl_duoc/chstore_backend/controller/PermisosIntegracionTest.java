package cl_duoc.chstore_backend.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import cl_duoc.chstore_backend.PruebaIntegracion;

/**
 * Matriz de permisos por perfil (Anexo 1): cada fila es método, ruta, perfil y
 * código HTTP esperado. "-" es un invitado sin sesión.
 * 401 = falta iniciar sesión; 403 = el perfil no tiene permiso.
 */
@DisplayName("Matriz de permisos por perfil")
class PermisosIntegracionTest extends PruebaIntegracion {

    private static final Map<String, Object> PRODUCTO = Map.of("codigo", "NUE-001", "nombre", "Nuevo", "precio", 1000,
            "stock", 3, "categoria", "Vestidos");
    private static final Map<String, Object> CATEGORIA = Map.of("nombre", "Faldas");
    private static final Map<String, Object> USUARIO = Map.of("run", "19011029K", "nombre", "N", "apellidos", "U",
            "correo", "nuevo@duoc.cl", "tipoUsuario", "Vendedor", "region", "RM", "comuna", "Santiago",
            "direccion", "x", "password", "1234");
    private static final Map<String, Object> COMPRA = Map.of("cliente", "Invitado", "estado", "Pendiente de despacho",
            "items", List.of(Map.of("codigo", "VES-001", "cantidad", 1)));

    private Object cuerpoPara(String metodo, String ruta) {
        if (metodo.equals("GET") || metodo.equals("DELETE")) return null;
        if (ruta.startsWith("/productos")) return metodo.equals("PUT") ? Map.of("precio", 999) : PRODUCTO;
        if (ruta.startsWith("/categorias")) return metodo.equals("PUT") ? Map.of("descripcion", "x") : CATEGORIA;
        if (ruta.startsWith("/usuarios")) return metodo.equals("PUT") ? Map.of("nombre", "Cambio") : USUARIO;
        if (ruta.startsWith("/boletas")) return metodo.equals("PUT") ? Map.of("estado", "Despachada") : COMPRA;
        return null;
    }

    @ParameterizedTest(name = "{2} {0} {1} -> {3}")
    @CsvSource({
            // Catálogo: lectura pública, escritura solo Administrador
            "GET,    /productos,            -,                 200",
            "GET,    /productos/VES-001,    -,                 200",
            "GET,    /categorias,           -,                 200",
            "POST,   /productos,            -,                 401",
            "POST,   /productos,            cliente@gmail.com, 403",
            "POST,   /productos,            vendedor@duoc.cl,  403",
            "POST,   /productos,            admin@duoc.cl,     201",
            "PUT,    /productos/VES-001,    vendedor@duoc.cl,  403",
            "PUT,    /productos/VES-001,    admin@duoc.cl,     200",
            "DELETE, /productos/VES-002,    -,                 401",
            "DELETE, /productos/VES-002,    vendedor@duoc.cl,  403",
            "DELETE, /productos/VES-002,    admin@duoc.cl,     204",
            "POST,   /categorias,           cliente@gmail.com, 403",
            "POST,   /categorias,           vendedor@duoc.cl,  403",
            "POST,   /categorias,           admin@duoc.cl,     201",
            "PUT,    /categorias/Blusas,    vendedor@duoc.cl,  403",
            "DELETE, /categorias/Blusas,    vendedor@duoc.cl,  403",
            "DELETE, /categorias/Blusas,    admin@duoc.cl,     204",

            // Usuarios: gestión solo Administrador; cada uno ve y edita su propia cuenta
            "GET,    /usuarios,             -,                 401",
            "GET,    /usuarios,             cliente@gmail.com, 403",
            "GET,    /usuarios,             vendedor@duoc.cl,  403",
            "GET,    /usuarios,             admin@duoc.cl,     200",
            "GET,    /usuarios/333333333,   cliente@gmail.com, 200",
            "GET,    /usuarios/111111111,   cliente@gmail.com, 403",
            "GET,    /usuarios/333333333,   admin@duoc.cl,     200",
            "PUT,    /usuarios/333333333,   cliente@gmail.com, 200",
            "PUT,    /usuarios/444444444,   cliente@gmail.com, 403",
            "PUT,    /usuarios/333333333,   vendedor@duoc.cl,  403",
            "POST,   /usuarios,             vendedor@duoc.cl,  403",
            "POST,   /usuarios,             admin@duoc.cl,     201",
            "DELETE, /usuarios/333333333,   vendedor@duoc.cl,  403",
            "DELETE, /usuarios/333333333,   admin@duoc.cl,     204",

            // Boletas: cualquiera compra; Administrador y Vendedor ven; solo Administrador modifica o elimina
            "POST,   /boletas,              -,                 201",
            "POST,   /boletas,              cliente@gmail.com, 201",
            "GET,    /boletas,              -,                 401",
            "GET,    /boletas,              cliente@gmail.com, 403",
            "GET,    /boletas,              vendedor@duoc.cl,  200",
            "GET,    /boletas,              admin@duoc.cl,     200",
            "GET,    /boletas/ORD-T1,       vendedor@duoc.cl,  200",
            "GET,    /boletas/ORD-T1,       cliente@gmail.com, 200",
            "GET,    /boletas/ORD-T2,       cliente@gmail.com, 403",
            "GET,    /boletas/mias,         -,                 401",
            "GET,    /boletas/mias,         cliente@gmail.com, 200",
            "PUT,    /boletas/ORD-T1,       cliente@gmail.com, 403",
            "PUT,    /boletas/ORD-T1,       vendedor@duoc.cl,  403",
            "PUT,    /boletas/ORD-T1,       admin@duoc.cl,     200",
            "DELETE, /boletas/ORD-T1,       vendedor@duoc.cl,  403",
            "DELETE, /boletas/ORD-T1,       admin@duoc.cl,     204",

            // Rutas que no existen en la política se niegan
            "GET,    /otra-cosa,            admin@duoc.cl,     403",
    })
    void permisoPorPerfil(String metodo, String ruta, String perfil, int esperado) throws Exception {
        String correo = perfil.equals("-") ? null : perfil;
        int obtenido = enviar(metodo, ruta, cuerpoPara(metodo, ruta), correo).andReturn().getResponse().getStatus();
        assertThat(obtenido).as("%s %s como %s", metodo, ruta, perfil).isEqualTo(esperado);
    }
}
