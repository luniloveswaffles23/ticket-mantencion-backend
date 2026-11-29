package cl.tickets.backend.security;

import cl.tickets.backend.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {
    private final SecretKey clave;
    private final long horas;

    public JwtService(@Value("${app.jwt.secret}") String secreto, @Value("${app.jwt.horas}") long horas) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.horas = horas;
    }

    public String generar(Usuario u) {
        long ahora = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim("nombre", u.getNombre())
                .claim("correo", u.getCorreo())
                .claim("rol", u.getRol())
                .issuedAt(new Date(ahora))
                .expiration(new Date(ahora + horas * 3_600_000L))
                .signWith(clave)
                .compact();
    }

    /** Devuelve el usuario del token, o vacío si el token es inválido, fue alterado o expiró. */
    public Optional<UsuarioAutenticado> leer(String token) {
        try {
            Claims datos = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            return Optional.of(new UsuarioAutenticado(
                    Long.valueOf(datos.getSubject()),
                    datos.get("nombre", String.class),
                    datos.get("correo", String.class),
                    datos.get("rol", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
