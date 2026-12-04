package com.aura.chatbot.controller;

import com.aura.chatbot.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping({"/api/auth/register", "/api/v1/auth/register"})
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        try {
            AuthService.User user = authService.register(
                    body.get("username"),
                    body.get("email"),
                    body.get("password")
            );
            String token = authService.createToken(user);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "token", token,
                    "user", Map.of(
                            "id", user.id(),
                            "username", user.username(),
                            "email", user.email(),
                            "role", user.role()
                    )
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    @PostMapping({"/api/auth/login", "/api/v1/auth/login"})
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        try {
            String identifier = body.getOrDefault("username", body.get("email"));
            AuthService.User user = authService.login(identifier, body.get("password"));
            String token = authService.createToken(user);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "token", token,
                    "user", Map.of(
                            "id", user.id(),
                            "username", user.username(),
                            "email", user.email(),
                            "role", user.role()
                    )
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    @GetMapping({"/api/auth/me", "/api/v1/auth/me"})
    public ResponseEntity<?> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "error", "Unauthorized"));
        }
        AuthService.User user = authService.verifyToken(authHeader.substring(7));
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "error", "Invalid token"));
        }
        return ResponseEntity.ok(Map.of(
                "success", true,
                "user", Map.of(
                        "id", user.id(),
                        "username", user.username(),
                        "email", user.email(),
                        "role", user.role()
                )
        ));
    }
}
