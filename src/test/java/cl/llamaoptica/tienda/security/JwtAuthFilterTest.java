package cl.llamaoptica.tienda.security;

import cl.llamaoptica.tienda.model.Rol;
import cl.llamaoptica.tienda.model.Usuario;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JwtAuthFilterTest {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres-123456";

    @Mock UsuarioRepository usuarios;

    JwtService jwt;
    JwtAuthFilter filtro;
    Usuario cliente;
    MockHttpServletRequest request;
    MockHttpServletResponse response;
    MockFilterChain cadena;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jwt = new JwtService(SECRETO, 60_000);
        filtro = new JwtAuthFilter(jwt, usuarios);

        cliente = new Usuario();
        cliente.setId(1L);
        cliente.setNombre("Cliente");
        cliente.setEmail("cliente@test.cl");
        cliente.setRol(Rol.CLIENTE);
        when(usuarios.findByEmailIgnoreCase("cliente@test.cl")).thenReturn(Optional.of(cliente));

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        cadena = new MockFilterChain();
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private void ejecutar(String authorization) throws Exception {
        if (authorization != null) request.addHeader("Authorization", authorization);
        filtro.doFilter(request, response, cadena);
    }

    @Test
    void sinCabeceraLaPeticionContinuaComoAnonima() throws Exception {
        ejecutar(null);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());          // la cadena siguió: el 401 lo decide Spring Security
    }

    @Test
    void cabeceraQueNoEsBearerSeIgnora() throws Exception {
        ejecutar("Basic abc123");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void tokenValidoAutenticaAlUsuarioConSuRol() throws Exception {
        ejecutar("Bearer " + jwt.generar(cliente));

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("cliente@test.cl", auth.getName());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE")));
    }

    @Test
    void elRolSeLeeDeLaBaseDeDatosNoDelToken() throws Exception {
        String tokenEmitidoComoCliente = jwt.generar(cliente);
        cliente.setRol(Rol.VENDEDOR);                 // el admin le cambió el rol después

        ejecutar("Bearer " + tokenEmitidoComoCliente);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR")));
        assertFalse(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE")));
    }

    @Test
    void tokenValidoDeUnUsuarioEliminadoNoAutentica() throws Exception {
        String token = jwt.generar(cliente);
        when(usuarios.findByEmailIgnoreCase("cliente@test.cl")).thenReturn(Optional.empty());

        ejecutar("Bearer " + token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void tokenBasuraNoAutenticaYNoLanzaExcepcion() throws Exception {
        ejecutar("Bearer abc");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void bearerVacioNoAutentica() throws Exception {
        ejecutar("Bearer ");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void tokenVencidoNoAutentica() throws Exception {
        JwtService yaVencido = new JwtService(SECRETO, -1_000);

        ejecutar("Bearer " + yaVencido.generar(cliente));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void tokenFirmadoConOtroSecretoNoAutentica() throws Exception {
        JwtService ajeno = new JwtService("otro-secreto-distinto-de-mas-de-32-caracteres-999", 60_000);

        ejecutar("Bearer " + ajeno.generar(cliente));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }
}
