package cl.tickets.backend.dto;

public record AuthResponse(String token, UsuarioDto usuario) {
}
