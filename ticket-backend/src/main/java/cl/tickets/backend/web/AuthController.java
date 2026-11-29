package cl.tickets.backend.web;

import cl.tickets.backend.dto.AuthResponse;
import cl.tickets.backend.dto.LoginRequest;
import cl.tickets.backend.dto.RegistroRequest;
import cl.tickets.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registro(@Valid @RequestBody RegistroRequest peticion) {
        return auth.registrar(peticion);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest peticion) {
        return auth.login(peticion);
    }
}
