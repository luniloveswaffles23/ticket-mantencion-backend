package cl.tickets.backend.service;

import cl.tickets.backend.dto.AuthResponse;
import cl.tickets.backend.dto.LoginRequest;
import cl.tickets.backend.dto.RegistroRequest;
import cl.tickets.backend.dto.UsuarioDto;
import cl.tickets.backend.model.Usuario;
import cl.tickets.backend.repository.UsuarioRepository;
import cl.tickets.backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final String correoAdmin;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt,
                       @Value("${app.admin-correo}") String correoAdmin) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
        this.correoAdmin = correoAdmin.trim().toLowerCase();
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest peticion) {
        String correo = peticion.correo().trim().toLowerCase();
        if (usuarios.existsByCorreo(correo)) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = new Usuario();
        u.setNombre(peticion.nombre().trim());
        u.setCorreo(correo);
        u.setClave(encoder.encode(peticion.clave()));
        u.setRol(correo.equals(correoAdmin) ? "ADMIN" : "USUARIO");
        u = usuarios.save(u);
        return new AuthResponse(jwt.generar(u), UsuarioDto.de(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest peticion) {
        Usuario u = usuarios.findByCorreo(peticion.correo().trim().toLowerCase())
                .orElseThrow(AuthService::credencialesInvalidas);
        if (!encoder.matches(peticion.clave(), u.getClave())) {
            throw credencialesInvalidas();
        }
        return new AuthResponse(jwt.generar(u), UsuarioDto.de(u));
    }

    private static ErrorNegocio credencialesInvalidas() {
        return new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
    }
}
