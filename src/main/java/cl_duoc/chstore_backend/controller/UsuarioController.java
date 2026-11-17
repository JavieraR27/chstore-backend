package cl_duoc.chstore_backend.controller;

import cl_duoc.chstore_backend.model.Usuario;
import cl_duoc.chstore_backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Optional;
import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @SuppressWarnings("unused")
    @Autowired
    private cl_duoc.chstore_backend.Security.JwtUtil jwtUtil; // Inyectamos el generador de tokens

    @GetMapping
    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    @PostMapping
    public Usuario crear(@RequestBody Usuario usuario) {
        return usuarioRepository.save(usuario);
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody Usuario credenciales) {
        Optional<Usuario> usuarioBD = usuarioRepository.findByCorreo(credenciales.getCorreo());
        
        // Verificamos si existe el usuario y si la contraseña coincide
        if (usuarioBD.isPresent() && usuarioBD.get().getContrasena().equals(credenciales.getContrasena())) {
            // Si es correcto, generamos el token JWT. 
            // (Asumo que tu modelo Usuario tiene un método getRol(). Si no lo tiene, ajusta esto).
            String token = jwtUtil.generateToken(usuarioBD.get().getCorreo(), usuarioBD.get().getRol());
            return ResponseEntity.ok(token);
        } else {
            // Si la contraseña está mal, devolvemos error 401 Unauthorized
            return ResponseEntity.status(401).body("Credenciales incorrectas");
        }
    }
}
