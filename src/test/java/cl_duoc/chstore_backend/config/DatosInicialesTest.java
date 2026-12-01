package cl_duoc.chstore_backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import cl_duoc.chstore_backend.model.Rol;
import cl_duoc.chstore_backend.repository.BoletaRepository;
import cl_duoc.chstore_backend.repository.CategoriaRepository;
import cl_duoc.chstore_backend.repository.ProductoRepository;
import cl_duoc.chstore_backend.repository.UsuarioRepository;

/** Arranca con una base vacía propia y la carga de datos de demostración activada. */
@SpringBootTest(properties = {
        "app.demo.cargar=true",
        "spring.datasource.url=jdbc:h2:mem:chstore_seed;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@DisplayName("Carga de datos de demostración")
class DatosInicialesTest {

    @Autowired CategoriaRepository categorias;
    @Autowired ProductoRepository productos;
    @Autowired UsuarioRepository usuarios;
    @Autowired BoletaRepository boletas;
    @Autowired PasswordEncoder encoder;

    @Test
    void cargaElCatalogoLasCuentasDemoYLasOrdenes() {
        assertThat(categorias.count()).isEqualTo(4);
        assertThat(productos.count()).isEqualTo(8);
        assertThat(boletas.count()).isEqualTo(4);

        var admin = usuarios.findByCorreoIgnoreCase("admin@duoc.cl").orElseThrow();
        assertThat(admin.getRol()).isEqualTo(Rol.Administrador);
        assertThat(encoder.matches("demo1234", admin.getPasswordHash())).isTrue();
        assertThat(usuarios.findByCorreoIgnoreCase("vendedor@duoc.cl").orElseThrow().getRol()).isEqualTo(Rol.Vendedor);
        assertThat(usuarios.findByCorreoIgnoreCase("cliente@gmail.com").orElseThrow().getRol()).isEqualTo(Rol.Cliente);

        // Más recientes primero: el listado empieza en ORD-1001, como en el frontend
        assertThat(boletas.findAllByOrderByIdDesc().get(0).getNumero()).isEqualTo("ORD-1001");
    }
}
