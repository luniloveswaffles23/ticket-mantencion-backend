package cl.tickets.backend.dto;

import cl.tickets.backend.model.Usuario;

public record UsuarioDto(Long id, String nombre, String correo, String rol) {
    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
    }
}
