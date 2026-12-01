package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.UsuarioDto;
import cl.llamaoptica.tienda.dto.Dtos.UsuarioRequest;
import cl.llamaoptica.tienda.model.Rol;
import cl.llamaoptica.tienda.model.Usuario;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioServiceTest {

    @Mock UsuarioRepository repo;
    @Mock PasswordEncoder encoder;

    UsuarioService service;
    Usuario admin;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(repo, encoder);
        admin = new Usuario();
        admin.setId(1L);
        admin.setNombre("Admin");
        admin.setEmail("admin@test.cl");
        admin.setPassword("HASH_VIEJO");
        admin.setRol(Rol.ADMINISTRADOR);
        when(repo.findById(1L)).thenReturn(Optional.of(admin));
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(encoder.encode("clave123")).thenReturn("HASH_NUEVO");
    }

    private UsuarioRequest request(String email, String password, String rol) {
        return new UsuarioRequest("Nombre", email, password, 30, rol);
    }

    // ---------- crear ----------

    @Test
    void crearSinContrasenaLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request("nuevo@test.cl", null, "CLIENTE")));
        assertEquals(400, ex.getStatusCode().value());
        verify(repo, never()).save(any(Usuario.class));
    }

    @Test
    void crearConContrasenaCortaLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request("nuevo@test.cl", "123", "CLIENTE")));
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void crearConCorreoRepetidoDevuelve409() {
        when(repo.existsByEmailIgnoreCase("admin@test.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request("admin@test.cl", "clave123", "CLIENTE")));
        assertEquals(409, ex.getStatusCode().value());
        verify(repo, never()).save(any(Usuario.class));
    }

    @Test
    void crearConRolInvalidoLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request("nuevo@test.cl", "clave123", "JEFE")));
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void crearGuardaLaContrasenaEncriptadaYElCorreoEnMinusculas() {
        UsuarioDto dto = service.crear(request("Nuevo@Test.CL", "clave123", "vendedor"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(repo).save(guardado.capture());
        assertEquals("HASH_NUEVO", guardado.getValue().getPassword());   // nunca en texto plano
        assertEquals("nuevo@test.cl", dto.email());
        assertEquals("VENDEDOR", dto.rol());
    }

    // ---------- actualizar ----------

    @Test
    void adminNoPuedeQuitarseSuPropioRol() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizar(1L, request("admin@test.cl", null, "CLIENTE"), "admin@test.cl"));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals(Rol.ADMINISTRADOR, admin.getRol());
        verify(repo, never()).save(any(Usuario.class));
    }

    @Test
    void adminSiPuedeCambiarElRolDeOtroUsuario() {
        Usuario otro = new Usuario();
        otro.setId(2L);
        otro.setEmail("otro@test.cl");
        otro.setPassword("HASH_OTRO");
        otro.setRol(Rol.CLIENTE);
        when(repo.findById(2L)).thenReturn(Optional.of(otro));
        when(repo.findByEmailIgnoreCase("otro@test.cl")).thenReturn(Optional.of(otro));

        UsuarioDto dto = service.actualizar(2L, request("otro@test.cl", null, "VENDEDOR"), "admin@test.cl");

        assertEquals("VENDEDOR", dto.rol());
    }

    @Test
    void actualizarSinContrasenaNoLaCambia() {
        when(repo.findByEmailIgnoreCase("admin@test.cl")).thenReturn(Optional.of(admin));

        service.actualizar(1L, request("admin@test.cl", "", "ADMINISTRADOR"), "admin@test.cl");

        assertEquals("HASH_VIEJO", admin.getPassword());
        verify(encoder, never()).encode(any());
    }

    @Test
    void actualizarConContrasenaNuevaLaEncripta() {
        when(repo.findByEmailIgnoreCase("admin@test.cl")).thenReturn(Optional.of(admin));

        service.actualizar(1L, request("admin@test.cl", "clave123", "ADMINISTRADOR"), "admin@test.cl");

        assertEquals("HASH_NUEVO", admin.getPassword());
    }

    @Test
    void actualizarConElCorreoDeOtroUsuarioDevuelve409() {
        Usuario otro = new Usuario();
        otro.setId(2L);
        otro.setEmail("otro@test.cl");
        when(repo.findByEmailIgnoreCase("otro@test.cl")).thenReturn(Optional.of(otro));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizar(1L, request("otro@test.cl", null, "ADMINISTRADOR"), "admin@test.cl"));
        assertEquals(409, ex.getStatusCode().value());
    }

    // ---------- eliminar ----------

    @Test
    void nadiePuedeEliminarSuPropiaCuenta() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(1L, "admin@test.cl"));
        assertEquals(400, ex.getStatusCode().value());
        verify(repo, never()).delete(any(Usuario.class));
    }

    @Test
    void eliminarOtroUsuarioLoBorra() {
        Usuario otro = new Usuario();
        otro.setId(2L);
        otro.setEmail("otro@test.cl");
        when(repo.findById(2L)).thenReturn(Optional.of(otro));

        service.eliminar(2L, "admin@test.cl");

        verify(repo).delete(otro);
    }

    @Test
    void eliminarUsuarioInexistenteDevuelve404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(99L, "admin@test.cl"));
        assertEquals(404, ex.getStatusCode().value());
    }
}
