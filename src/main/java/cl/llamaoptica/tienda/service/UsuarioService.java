package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.UsuarioDto;
import cl.llamaoptica.tienda.dto.Dtos.UsuarioRequest;
import cl.llamaoptica.tienda.model.Rol;
import cl.llamaoptica.tienda.model.Usuario;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    public List<UsuarioDto> listar() { return repo.findAll().stream().map(this::dto).toList(); }

    public UsuarioDto obtener(Long id) { return dto(buscar(id)); }

    public UsuarioDto crear(UsuarioRequest r) {
        if (r.password() == null || r.password().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 6 caracteres");
        }
        if (repo.existsByEmailIgnoreCase(r.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.setPassword(encoder.encode(r.password()));
        return dto(repo.save(aplicar(u, r)));
    }

    public UsuarioDto actualizar(Long id, UsuarioRequest r, String emailQuienActualiza) {
        Usuario u = buscar(id);
        // Un administrador no puede degradarse a sí mismo: así siempre queda al menos un administrador en el sistema
        if (u.getEmail().equalsIgnoreCase(emailQuienActualiza)
                && u.getRol() == Rol.ADMINISTRADOR
                && !Rol.ADMINISTRADOR.name().equalsIgnoreCase(r.rol().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes quitarte tu propio rol de administrador");
        }
        repo.findByEmailIgnoreCase(r.email()).ifPresent(otro -> {
            if (!otro.getId().equals(id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya pertenece a otro usuario");
        });
        if (r.password() != null && !r.password().isBlank()) {
            if (r.password().length() < 6) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 6 caracteres");
            u.setPassword(encoder.encode(r.password()));
        }
        return dto(repo.save(aplicar(u, r)));
    }

    public void eliminar(Long id, String emailQuienElimina) {
        Usuario u = buscar(id);
        if (u.getEmail().equalsIgnoreCase(emailQuienElimina)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propia cuenta");
        }
        repo.delete(u);
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private Usuario aplicar(Usuario u, UsuarioRequest r) {
        u.setNombre(r.nombre());
        u.setEmail(r.email().trim().toLowerCase());
        u.setEdad(r.edad());
        try {
            u.setRol(Rol.valueOf(r.rol().trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol inválido. Usa ADMINISTRADOR, VENDEDOR o CLIENTE");
        }
        return u;
    }

    private UsuarioDto dto(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getEmail(), u.getEdad(), u.getRol().name());
    }
}
