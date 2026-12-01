package cl.llamaoptica.tienda.controller;

import cl.llamaoptica.tienda.dto.Dtos.*;
import cl.llamaoptica.tienda.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @Operation(summary = "Iniciar sesión (devuelve el JWT)")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @Operation(summary = "Registrar un cliente nuevo")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return auth.registrar(req);
    }

    @Operation(summary = "Renovar el token (requiere un token todavía vigente)")
    @PostMapping("/refresh")
    public AuthResponse refresh(Authentication authentication) {
        return auth.renovar(authentication.getName());
    }

    @Operation(summary = "Actualizar el perfil de la cuenta autenticada")
    @PutMapping("/profile")
    public AuthResponse actualizarPerfil(@Valid @RequestBody PerfilRequest req, Authentication authentication) {
        return auth.actualizarPerfil(authentication.getName(), req);
    }
}
