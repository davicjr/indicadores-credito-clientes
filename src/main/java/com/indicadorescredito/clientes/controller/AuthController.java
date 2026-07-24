package com.indicadorescredito.clientes.controller;

import com.indicadorescredito.clientes.dto.LoginRequest;
import com.indicadorescredito.clientes.dto.LoginResponse;
import com.indicadorescredito.clientes.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return new LoginResponse(authService.login(request.usuario(), request.senha()));
    }
}
