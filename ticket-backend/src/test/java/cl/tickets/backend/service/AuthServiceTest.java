package cl.tickets.backend.service;

import cl.tickets.backend.dto.AuthResponse;
import cl.tickets.backend.dto.LoginRequest;
import cl.tickets.backend.dto.RegistroRequest;
import cl.tickets.backend.model.Usuario;
import cl.tickets.backend.repository.UsuarioRepository;
import cl.tickets.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService servicio;

    @BeforeEach
    void preparar() {
        JwtService jwt = new JwtService("un-secreto-de-pruebas-con-mas-de-treinta-y-dos-caracteres", 1);
        servicio = new AuthService(usuarios, encoder, jwt, "admin@colegio.cl");
    }

    @Test
    void registrar_cifraLaClaveYAsignaRolUsuario() {
        when(usuarios.existsByCorreo("luna@duocuc.cl")).thenReturn(false);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthResponse r = servicio.registrar(new RegistroRequest(" Luna ", "LUNA@duocuc.cl", "secreta1"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        assertEquals("luna@duocuc.cl", guardado.getValue().getCorreo());
        assertEquals("Luna", guardado.getValue().getNombre());
        assertEquals("USUARIO", guardado.getValue().getRol());
        assertNotEquals("secreta1", guardado.getValue().getClave());
        assertTrue(encoder.matches("secreta1", guardado.getValue().getClave()));
        assertFalse(r.token().isBlank());
    }

    @Test
    void registrar_conElCorreoDelAdministradorAsignaRolAdmin() {
        when(usuarios.existsByCorreo("admin@colegio.cl")).thenReturn(false);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse r = servicio.registrar(new RegistroRequest("Admin", "admin@colegio.cl", "secreta1"));

        assertEquals("ADMIN", r.usuario().rol());
    }

    @Test
    void registrar_conCorreoRepetidoDaConflicto() {
        when(usuarios.existsByCorreo("luna@duocuc.cl")).thenReturn(true);

        ErrorNegocio e = assertThrows(ErrorNegocio.class,
                () -> servicio.registrar(new RegistroRequest("Luna", "luna@duocuc.cl", "secreta1")));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
    }

    private Usuario guardado() {
        Usuario u = new Usuario();
        u.setId(2L);
        u.setNombre("Luna");
        u.setCorreo("luna@duocuc.cl");
        u.setClave(encoder.encode("secreta1"));
        u.setRol("USUARIO");
        return u;
    }

    @Test
    void login_conCredencialesCorrectasEntregaToken() {
        when(usuarios.findByCorreo("luna@duocuc.cl")).thenReturn(Optional.of(guardado()));

        AuthResponse r = servicio.login(new LoginRequest("Luna@duocuc.cl", "secreta1"));

        assertEquals("Luna", r.usuario().nombre());
        assertFalse(r.token().isBlank());
    }

    @Test
    void login_conClaveIncorrectaDa401() {
        when(usuarios.findByCorreo("luna@duocuc.cl")).thenReturn(Optional.of(guardado()));

        ErrorNegocio e = assertThrows(ErrorNegocio.class,
                () -> servicio.login(new LoginRequest("luna@duocuc.cl", "mala")));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }

    @Test
    void login_conCorreoInexistenteDa401() {
        when(usuarios.findByCorreo("nadie@duocuc.cl")).thenReturn(Optional.empty());

        ErrorNegocio e = assertThrows(ErrorNegocio.class,
                () -> servicio.login(new LoginRequest("nadie@duocuc.cl", "secreta1")));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }
}
