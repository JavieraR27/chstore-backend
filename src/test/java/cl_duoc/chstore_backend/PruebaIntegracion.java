package cl_duoc.chstore_backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import cl_duoc.chstore_backend.model.Boleta;
import cl_duoc.chstore_backend.model.Categoria;
import cl_duoc.chstore_backend.model.EstadoBoleta;
import cl_duoc.chstore_backend.model.Producto;
import cl_duoc.chstore_backend.model.Rol;
import cl_duoc.chstore_backend.model.Usuario;
import cl_duoc.chstore_backend.repository.BoletaRepository;
import cl_duoc.chstore_backend.repository.CategoriaRepository;
import cl_duoc.chstore_backend.repository.ProductoRepository;
import cl_duoc.chstore_backend.repository.RefreshTokenRepository;
import cl_duoc.chstore_backend.repository.UsuarioRepository;
import cl_duoc.chstore_backend.security.LimitadorIntentos;

/**
 * Base de las pruebas de integración: levanta la aplicación completa con H2 y
 * antes de cada prueba deja la base con un catálogo mínimo y una cuenta por perfil.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class PruebaIntegracion {

    protected static final String API = "/api/v1";
    protected static final String CLAVE = "clave123";
    protected static final String ADMIN = "admin@duoc.cl";
    protected static final String VENDEDOR = "vendedor@duoc.cl";
    protected static final String CLIENTE = "cliente@gmail.com";
    protected static final String OTRO_CLIENTE = "otro@gmail.com";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected CategoriaRepository categorias;
    @Autowired protected ProductoRepository productos;
    @Autowired protected UsuarioRepository usuarios;
    @Autowired protected BoletaRepository boletas;
    @Autowired protected RefreshTokenRepository sesiones;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected LimitadorIntentos limitador;

    @BeforeEach
    void prepararBase() {
        sesiones.deleteAll();
        boletas.deleteAll();
        productos.deleteAll();
        categorias.deleteAll();
        usuarios.deleteAll();
        limitador.reiniciar();

        Categoria vestidos = categorias.save(new Categoria("Vestidos", "Vestidos largos y cortos"));
        categorias.save(new Categoria("Blusas", "Blusas livianas"));
        producto("VES-001", "Vestido Negro", 20000, 10, 5, 2, vestidos);
        producto("VES-002", "Vestido Rojo", 15000, 0, 1, 2, vestidos);

        usuario("111111111", "Admin", ADMIN, Rol.Administrador);
        usuario("222222222", "Vendedor", VENDEDOR, Rol.Vendedor);
        usuario("333333333", "Cliente", CLIENTE, Rol.Cliente);
        usuario("444444444", "Otro", OTRO_CLIENTE, Rol.Cliente);

        // Una orden pagada y una rechazada para pruebas de estado
        boleta("ORD-T1", CLIENTE, EstadoBoleta.PENDIENTE_DESPACHO);
        boleta("ORD-T2", OTRO_CLIENTE, EstadoBoleta.PAGO_RECHAZADO);
    }

    protected Producto producto(String codigo, String nombre, int precio, int descuento, int stock, int critico, Categoria categoria) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setPrecio(precio);
        p.setDescuento(descuento);
        p.setStock(stock);
        p.setStockCritico(critico);
        p.setCategoria(categoria);
        return productos.save(p);
    }

    protected Usuario usuario(String run, String nombre, String correo, Rol rol) {
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(nombre);
        u.setApellidos("Prueba");
        u.setCorreo(correo);
        u.setRol(rol);
        u.setRegion("RM");
        u.setComuna("Santiago");
        u.setDireccion("Calle 123");
        u.setPasswordHash(encoder.encode(CLAVE));
        return usuarios.save(u);
    }

    protected Boleta boleta(String numero, String correo, EstadoBoleta estado) {
        Boleta b = new Boleta();
        b.setNumero(numero);
        b.setCliente("Cliente");
        b.setCorreo(correo);
        b.setFecha(LocalDate.now());
        b.setEstado(estado);
        b.setTotal(10000);
        b.setSubtotal(10000);
        return boletas.save(b);
    }

    /** Inicia sesión y devuelve la respuesta completa (token, refreshToken, usuario). */
    protected JsonNode sesion(String correo) throws Exception {
        String respuesta = mvc.perform(post(API + "/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(Map.of("correo", correo, "password", CLAVE))))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta);
    }

    protected String token(String correo) throws Exception {
        return sesion(correo).get("token").asText();
    }

    protected String cuerpo(Object objeto) throws Exception {
        return json.writeValueAsString(objeto);
    }

    protected JsonNode leer(ResultActions resultado) throws Exception {
        return json.readTree(resultado.andReturn().getResponse().getContentAsString());
    }

    /** Petición con cuerpo JSON y, si se indica, con el token de esa cuenta. */
    protected ResultActions enviar(String metodo, String ruta, Object cuerpo, String correo) throws Exception {
        MockHttpServletRequestBuilder peticion = switch (metodo) {
            case "GET" -> get(API + ruta);
            case "POST" -> post(API + ruta);
            case "PUT" -> put(API + ruta);
            case "DELETE" -> delete(API + ruta);
            default -> throw new IllegalArgumentException(metodo);
        };
        if (cuerpo != null) peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo(cuerpo));
        if (correo != null) peticion.header("Authorization", "Bearer " + token(correo));
        return mvc.perform(peticion);
    }
}
