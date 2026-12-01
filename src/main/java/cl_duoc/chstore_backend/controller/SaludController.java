package cl_duoc.chstore_backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/salud")
@Tag(name = "Salud", description = "Estado del servicio")
public class SaludController {

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Comprobar que la API responde")
    public Map<String, String> salud() {
        return Map.of("estado", "ok");
    }
}
