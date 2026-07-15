package com.interviewdeck.controller;

import com.interviewdeck.dto.AuthResponse;
import com.interviewdeck.dto.LoginRequest;
import com.interviewdeck.dto.RegisterRequest;
import com.interviewdeck.model.User;
import com.interviewdeck.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public Map<String, String> me(@AuthenticationPrincipal User user) {
        return Map.of("name", user.getName(), "email", user.getEmail());
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
