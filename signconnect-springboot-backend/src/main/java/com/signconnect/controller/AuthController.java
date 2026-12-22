package com.signconnect.controller;

import com.signconnect.model.User;
import com.signconnect.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record AuthRequest(
            String name,
            String email,
            String mobile,
            String password
    ) {}

    public record AuthResponse(
            String message,
            String name,
            String email
    ) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest request) {
        try {
            User user = authService.register(
                    request.name(),
                    request.email(),
                    request.mobile(),
                    request.password()
            );

            return ResponseEntity.ok(
                    new AuthResponse(
                            "Registration successful",
                            user.getName(),
                            user.getEmail()
                    )
            );

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        try {
            User user = authService.login(
                    request.email(),
                    request.password()
            );

            return ResponseEntity.ok(
                    new AuthResponse(
                            "Login successful",
                            user.getName(),
                            user.getEmail()
                    )
            );

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}