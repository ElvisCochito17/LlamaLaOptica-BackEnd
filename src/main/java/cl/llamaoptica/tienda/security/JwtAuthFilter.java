package cl.llamaoptica.tienda.security;

import cl.llamaoptica.tienda.model.Usuario;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Lee "Authorization: Bearer <token>", lo valida y deja al usuario autenticado en el contexto.
 * El token solo prueba QUIÉN es (email); el rol se vuelve a leer de la BD en cada petición, así un usuario
 * eliminado o al que le cambiaron el rol pierde los permisos de inmediato y no cuando venza su token.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarios;

    public JwtAuthFilter(JwtService jwtService, UsuarioRepository usuarios) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.validar(header.substring(7));
                Optional<Usuario> usuario = usuarios.findByEmailIgnoreCase(claims.getSubject());
                if (usuario.isPresent()) {
                    var auth = new UsernamePasswordAuthenticationToken(
                            usuario.get().getEmail(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.get().getRol().name())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                } else {
                    SecurityContextHolder.clearContext(); // el usuario ya no existe: sigue como anónimo -> 401
                }
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext(); // token inválido o vencido: sigue como anónimo -> 401
            }
        }
        chain.doFilter(request, response);
    }
}
