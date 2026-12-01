package cl_duoc.chstore_backend.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
import cl_duoc.chstore_backend.repository.UsuarioRepository;

/**
 * Carga los datos de demostración (seed/datos.json) la primera vez que se inicia
 * el backend con la base vacía: categorías, productos, una cuenta por perfil
 * y algunas órdenes de ejemplo. Se desactiva con app.demo.cargar=false.
 */
@Component
@ConditionalOnProperty(name = "app.demo.cargar", havingValue = "true", matchIfMissing = true)
public class DatosIniciales implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final BoletaRepository boletas;
    private final PasswordEncoder encoder;
    private final ObjectMapper json;
    private final String passwordDemo;

    public DatosIniciales(CategoriaRepository categorias, ProductoRepository productos, UsuarioRepository usuarios,
            BoletaRepository boletas, PasswordEncoder encoder, ObjectMapper json,
            @Value("${app.demo.password}") String passwordDemo) {
        this.categorias = categorias;
        this.productos = productos;
        this.usuarios = usuarios;
        this.boletas = boletas;
        this.encoder = encoder;
        this.json = json;
        this.passwordDemo = passwordDemo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (categorias.count() > 0) return;

        JsonNode datos;
        try (InputStream entrada = new ClassPathResource("seed/datos.json").getInputStream()) {
            datos = json.readTree(entrada);
        }

        datos.get("categorias").forEach(c -> categorias.save(new Categoria(c.get("nombre").asText(), texto(c, "descripcion"))));

        datos.get("productos").forEach(p -> {
            Producto producto = new Producto();
            producto.setCodigo(p.get("codigo").asText());
            producto.setNombre(p.get("nombre").asText());
            producto.setDescripcion(texto(p, "descripcion"));
            producto.setPrecio(p.get("precio").asInt());
            producto.setDescuento(p.path("descuento").asInt(0));
            producto.setStock(p.get("stock").asInt());
            producto.setStockCritico(p.path("stockCritico").asInt(0));
            producto.setAtributos(texto(p, "atributos"));
            producto.setImagen(texto(p, "imagen"));
            List<String> galeria = new ArrayList<>();
            p.path("galeria").forEach(url -> galeria.add(url.asText()));
            producto.setGaleria(galeria);
            producto.setCategoria(categorias.findByNombreIgnoreCase(p.get("categoria").asText()).orElseThrow());
            productos.save(producto);
        });

        String hash = encoder.encode(passwordDemo);
        datos.get("usuarios").forEach(u -> {
            Usuario usuario = new Usuario();
            usuario.setRun(u.get("run").asText());
            usuario.setNombre(u.get("nombre").asText());
            usuario.setApellidos(u.get("apellidos").asText());
            usuario.setCorreo(u.get("correo").asText().toLowerCase(Locale.ROOT));
            usuario.setRol(Rol.valueOf(u.get("tipoUsuario").asText()));
            usuario.setRegion(texto(u, "region"));
            usuario.setComuna(texto(u, "comuna"));
            usuario.setDireccion(texto(u, "direccion"));
            usuario.setFechaNacimiento(texto(u, "fechaNacimiento"));
            usuario.setPasswordHash(hash);
            usuarios.save(usuario);
        });

        // Se insertan al revés para que el listado (más recientes primero) quede ORD-1001, ORD-1002...
        List<JsonNode> ordenes = new ArrayList<>();
        datos.get("ordenes").forEach(ordenes::add);
        for (int i = ordenes.size() - 1; i >= 0; i--) {
            JsonNode o = ordenes.get(i);
            Boleta boleta = new Boleta();
            boleta.setNumero(o.get("numero").asText());
            boleta.setCliente(o.get("cliente").asText());
            boleta.setCorreo(texto(o, "correo"));
            boleta.setFecha(LocalDate.parse(o.get("fecha").asText()));
            boleta.setCantidadProductos(o.get("productos").asInt());
            boleta.setSubtotal(o.get("total").asInt());
            boleta.setTotal(o.get("total").asInt());
            boleta.setEstado(EstadoBoleta.desdeTexto(o.get("estado").asText()).orElseThrow());
            if (boleta.getCorreo() != null) usuarios.findByCorreoIgnoreCase(boleta.getCorreo()).ifPresent(boleta::setUsuario);
            boletas.save(boleta);
        }

        log.info("Datos de demostración cargados: {} categorías, {} productos, {} usuarios y {} órdenes.",
                categorias.count(), productos.count(), usuarios.count(), boletas.count());
    }

    /** Texto opcional del JSON: ausente o vacío queda como null. */
    private static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor == null || valor.isNull() || valor.asText().isBlank() ? null : valor.asText();
    }
}
