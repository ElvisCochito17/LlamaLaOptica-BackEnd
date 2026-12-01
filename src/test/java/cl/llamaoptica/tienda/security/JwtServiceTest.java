package cl.llamaoptica.tienda.security;

import cl.llamaoptica.tienda.model.Rol;
import cl.llamaoptica.tienda.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "una-clave-de-prueba-bien-larga-de-mas-de-32-caracteres";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setEmail("a@a.cl");
        u.setNombre("A");
        u.setRol(Rol.VENDEDOR);
        return u;
    }

    @Test
    void tokenValidoContieneEmailYRol() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        Claims c = jwt.validar(jwt.generar(usuario()));
        assertEquals("a@a.cl", c.getSubject());
        assertEquals("VENDEDOR", c.get("rol", String.class));
    }

    @Test
    void tokenVencidoSeRechaza() {
        JwtService jwt = new JwtService(SECRET, -1000);
        String token = jwt.generar(usuario());
        assertThrows(JwtException.class, () -> jwt.validar(token));
    }

    @Test
    void tokenManipuladoSeRechaza() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generar(usuario());
        String[] parts = token.split("\\.");
        String signature = parts[2];
        String replacement = signature.charAt(0) == 'A' ? "B" : "A";
        String tamperedToken = parts[0] + "." + parts[1] + "." + replacement + signature.substring(1);
        assertThrows(JwtException.class, () -> jwt.validar(tamperedToken));
    }
}
