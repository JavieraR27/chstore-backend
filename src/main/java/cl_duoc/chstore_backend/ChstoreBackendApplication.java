package cl_duoc.chstore_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ChstoreBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChstoreBackendApplication.class, args);
    }
}
