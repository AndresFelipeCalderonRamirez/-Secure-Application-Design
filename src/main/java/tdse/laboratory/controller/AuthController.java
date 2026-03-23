package tdse.laboratory.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import tdse.laboratory.model.User;
import tdse.laboratory.repository.UserRepository;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")   // Cambia * por tu dominio Apache en producción
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String rawPassword = body.get("password");

        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.status(409).body("Usuario ya existe");
        }

        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPassword));
        userRepository.save(u);

        return ResponseEntity.ok(Map.of("mensaje", "Registro exitoso"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String rawPassword = body.get("password");

        Optional<User> opt = userRepository.findByUsername(username);

        if (opt.isPresent() && passwordEncoder.matches(rawPassword, opt.get().getPassword())) {
            return ResponseEntity.ok(Map.of("status", "ok", "user", username));
        }

        return ResponseEntity.status(401).body("Credenciales inválidas");
    }
}