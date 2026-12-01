package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.*;
import cl.llamaoptica.tienda.model.Rol;
import cl.llamaoptica.tienda.model.Usuario;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import cl.llamaoptica.tienda.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse login(LoginRequest req) {
        Usuario u = usuarios.findByEmailIgnoreCase(req.email())
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return respuesta(u);
    }

    /** El registro público siempre crea un CLIENTE (nadie puede auto-asignarse otro rol). */
    public AuthResponse registrar(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.setNombre(req.nombre().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(req.password()));
        u.setEdad(req.edad());
        u.setRol(Rol.CLIENTE);
        return respuesta(usuarios.save(u));
    }

    /** Renovación: con un token todavía válido se entrega uno nuevo (y se relee el rol desde la BD). */
    public AuthResponse renovar(String email) {
        Usuario u = usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no existe"));
        return respuesta(u);
    }

    public AuthResponse actualizarPerfil(String emailActual, PerfilRequest req) {
        Usuario u = usuarios.findByEmailIgnoreCase(emailActual)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no existe"));
        usuarios.findByEmailIgnoreCase(req.email()).ifPresent(otro -> {
            if (!otro.getId().equals(u.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya pertenece a otro usuario");
            }
        });
        u.setNombre(req.nombre().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setEdad(req.edad());
        return respuesta(usuarios.save(u));
    }

    private AuthResponse respuesta(Usuario u) {
        return new AuthResponse(jwt.generar(u), u.getId(), u.getNombre(), u.getEmail(), u.getRol().name(), u.getEdad());
    }
}
