package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.AuthResponse;
import cl.llamaoptica.tienda.dto.Dtos.LoginRequest;
import cl.llamaoptica.tienda.dto.Dtos.PerfilRequest;
import cl.llamaoptica.tienda.dto.Dtos.RegisterRequest;
import cl.llamaoptica.tienda.model.Rol;
import cl.llamaoptica.tienda.model.Usuario;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import cl.llamaoptica.tienda.security.JwtService;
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
class AuthServiceTest {

    @Mock UsuarioRepository usuarios;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;

    AuthService service;
    Usuario cliente;

    @BeforeEach
    void setUp() {
        service = new AuthService(usuarios, encoder, jwt);
        cliente = new Usuario();
        cliente.setId(1L);
        cliente.setNombre("Cliente Demo");
        cliente.setEmail("cliente@test.cl");
        cliente.setPassword("HASH");
        cliente.setEdad(30);
        cliente.setRol(Rol.CLIENTE);

        when(usuarios.findByEmailIgnoreCase("cliente@test.cl")).thenReturn(Optional.of(cliente));
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(encoder.matches("Cliente123", "HASH")).thenReturn(true);
        when(encoder.encode("clave123")).thenReturn("HASH_NUEVO");
        when(jwt.generar(any(Usuario.class))).thenReturn("TOKEN");
    }

    // ---------- login ----------

    @Test
    void loginCorrectoDevuelveTokenYDatosDelUsuario() {
        AuthResponse r = service.login(new LoginRequest("cliente@test.cl", "Cliente123"));

        assertEquals("TOKEN", r.token());
        assertEquals(1L, r.id());
        assertEquals("cliente@test.cl", r.email());
        assertEquals("CLIENTE", r.rol());
    }

    @Test
    void loginConContrasenaIncorrectaDevuelve401() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("cliente@test.cl", "mala")));
        assertEquals(401, ex.getStatusCode().value());
    }

    @Test
    void loginConCorreoInexistenteDevuelve401() {
        when(usuarios.findByEmailIgnoreCase("nadie@test.cl")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("nadie@test.cl", "Cliente123")));
        assertEquals(401, ex.getStatusCode().value());
    }

    @Test
    void elMensajeDeErrorDelLoginNoRevelaSiElCorreoExiste() {
        when(usuarios.findByEmailIgnoreCase("nadie@test.cl")).thenReturn(Optional.empty());

        String conCorreoMalo = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("nadie@test.cl", "x"))).getReason();
        String conClaveMala = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("cliente@test.cl", "x"))).getReason();

        assertEquals(conCorreoMalo, conClaveMala);
    }

    // ---------- registro ----------

    @Test
    void registrarSiempreCreaUnCliente() {
        AuthResponse r = service.registrar(new RegisterRequest("Camila Rojas", "camila@test.cl", "clave123", 28));

        assertEquals("CLIENTE", r.rol());
        assertEquals("TOKEN", r.token());
    }

    @Test
    void registrarEncriptaLaContrasenaYNormalizaElCorreo() {
        service.registrar(new RegisterRequest("  Camila Rojas ", "  Camila@Test.CL ", "clave123", 28));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        assertEquals("HASH_NUEVO", guardado.getValue().getPassword());
        assertEquals("camila@test.cl", guardado.getValue().getEmail());
        assertEquals("Camila Rojas", guardado.getValue().getNombre());
        assertEquals(Rol.CLIENTE, guardado.getValue().getRol());
    }

    @Test
    void registrarConCorreoYaRegistradoDevuelve409() {
        when(usuarios.existsByEmailIgnoreCase("cliente@test.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrar(new RegisterRequest("Otro", "cliente@test.cl", "clave123", 20)));
        assertEquals(409, ex.getStatusCode().value());
        verify(usuarios, never()).save(any(Usuario.class));
    }

    // ---------- renovar ----------

    @Test
    void renovarEntregaUnTokenNuevo() {
        AuthResponse r = service.renovar("cliente@test.cl");

        assertEquals("TOKEN", r.token());
        assertEquals("CLIENTE", r.rol());
    }

    @Test
    void renovarConUsuarioEliminadoDevuelve401() {
        when(usuarios.findByEmailIgnoreCase("fantasma@test.cl")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.renovar("fantasma@test.cl"));
        assertEquals(401, ex.getStatusCode().value());
    }

    // ---------- perfil ----------

    @Test
    void actualizarPerfilCambiaNombreCorreoYEdad() {
        AuthResponse r = service.actualizarPerfil("cliente@test.cl",
                new PerfilRequest("  Nuevo Nombre ", "Nuevo@Test.cl", 40));

        assertEquals("Nuevo Nombre", cliente.getNombre());
        assertEquals("nuevo@test.cl", cliente.getEmail());
        assertEquals(40, cliente.getEdad());
        assertEquals("nuevo@test.cl", r.email());
    }

    @Test
    void actualizarPerfilConservandoElMismoCorreoEsValido() {
        AuthResponse r = service.actualizarPerfil("cliente@test.cl",
                new PerfilRequest("Cliente Demo", "cliente@test.cl", 31));

        assertEquals("TOKEN", r.token());
        assertEquals(31, cliente.getEdad());
    }

    @Test
    void actualizarPerfilConElCorreoDeOtroUsuarioDevuelve409() {
        Usuario otro = new Usuario();
        otro.setId(2L);
        otro.setEmail("otro@test.cl");
        when(usuarios.findByEmailIgnoreCase("otro@test.cl")).thenReturn(Optional.of(otro));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizarPerfil("cliente@test.cl", new PerfilRequest("Cliente Demo", "otro@test.cl", 30)));
        assertEquals(409, ex.getStatusCode().value());
        assertEquals("cliente@test.cl", cliente.getEmail());   // no se modificó nada
    }

    @Test
    void actualizarPerfilNoPermiteCambiarElRol() {
        service.actualizarPerfil("cliente@test.cl", new PerfilRequest("Cliente Demo", "cliente@test.cl", 30));

        assertEquals(Rol.CLIENTE, cliente.getRol());
    }
}
