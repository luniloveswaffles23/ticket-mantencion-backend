package cl.tickets.backend.service;

import cl.tickets.backend.model.Usuario;
import cl.tickets.backend.security.JwtService;
import cl.tickets.backend.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRETO = "un-secreto-de-pruebas-con-mas-de-treinta-y-dos-caracteres";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setNombre("Luna");
        u.setCorreo("luna@duocuc.cl");
        u.setRol("ADMIN");
        return u;
    }

    @Test
    void tokenGeneradoSePuedeLeer() {
        JwtService jwt = new JwtService(SECRETO, 1);

        Optional<UsuarioAutenticado> leido = jwt.leer(jwt.generar(usuario()));

        assertTrue(leido.isPresent());
        assertEquals(7L, leido.get().id());
        assertEquals("Luna", leido.get().nombre());
        assertTrue(leido.get().esAdmin());
    }

    @Test
    void tokenAlteradoOConOtraClaveSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, 1);
        JwtService otro = new JwtService("otro-secreto-distinto-que-tambien-es-bastante-largo", 1);
        String token = jwt.generar(usuario());

        assertTrue(jwt.leer(token + "x").isEmpty());
        assertTrue(otro.leer(token).isEmpty());
        assertTrue(jwt.leer("esto-no-es-un-token").isEmpty());
    }

    @Test
    void tokenExpiradoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, -1);

        assertTrue(jwt.leer(jwt.generar(usuario())).isEmpty());
    }
}
