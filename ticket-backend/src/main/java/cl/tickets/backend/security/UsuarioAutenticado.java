package cl.tickets.backend.security;

/** Datos del usuario que hace la petición (salen del token JWT). */
public record UsuarioAutenticado(Long id, String nombre, String correo, String rol) {
    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }
}
