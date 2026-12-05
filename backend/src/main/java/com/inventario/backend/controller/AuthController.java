package com.inventario.backend.controller;

import com.inventario.backend.config.AutenticacionConfig;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AutenticacionConfig autenticacion;

    public AuthController(AutenticacionConfig autenticacion) {
        this.autenticacion = autenticacion;
    }

    public record LoginRequest(String usuario, String clave) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req, HttpSession session) {
        if (req == null || !autenticacion.autenticar(req.usuario(), req.clave())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", "Usuario o contraseña incorrectos."));
        }
        String usuario = req.usuario().trim().toUpperCase();
        session.setAttribute("usuario", usuario);
        session.setAttribute("rol", "ADMIN".equals(usuario) ? "ADMIN" : "CAJA");
        return ResponseEntity.ok(Map.of("usuario", usuario, "rol", session.getAttribute("rol")));
    }

    @GetMapping("/me")
    public Map<String, String> me(HttpSession session) {
        return Map.of("usuario", (String) session.getAttribute("usuario"),
                "rol", (String) session.getAttribute("rol"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }
}
