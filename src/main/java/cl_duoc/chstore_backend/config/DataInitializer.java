package cl_duoc.chstore_backend.config;

import cl_duoc.chstore_backend.model.Producto;
import cl_duoc.chstore_backend.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(ProductoRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                Producto p1 = new Producto();
                p1.setCodigo("PROD001");
                p1.setNombre("Polera Basica");
                p1.setDescripcion("Polera 100% algodon");
                p1.setPrecio(12990.0);
                p1.setStock(20);
                p1.setCategoria("Ropa");
                p1.setImagenUrl("https://via.placeholder.com/150");
                repository.save(p1);

                Producto p2 = new Producto();
                p2.setCodigo("PROD002");
                p2.setNombre("Jeans Slim Fit");
                p2.setDescripcion("Pantalón mezclilla");
                p2.setPrecio(29990.0);
                p2.setStock(15);
                p2.setCategoria("Pantalones");
                p2.setImagenUrl("https://via.placeholder.com/150");
                repository.save(p2);
            }
        };
    }
}