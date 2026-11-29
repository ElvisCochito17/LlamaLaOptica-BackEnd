package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.*;
import cl.llamaoptica.tienda.model.*;
import cl.llamaoptica.tienda.repository.BoletaRepository;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BoletaServiceTest {

    @Mock BoletaRepository boletas;
    @Mock ProductoRepository productos;
    @Mock UsuarioRepository usuarios;

    BoletaService service;
    Usuario cliente;
    Producto lentes;

    @BeforeEach
    void setUp() {
        service = new BoletaService(boletas, productos, usuarios);
        cliente = new Usuario();
        cliente.setId(1L);
        cliente.setNombre("Cliente");
        cliente.setEmail("cliente@test.cl");
        cliente.setRol(Rol.CLIENTE);
        lentes = new Producto();
        lentes.setId(5L);
        lentes.setTitulo("Lentes test");
        lentes.setPrecio(10000);
        lentes.setStock(3);
        when(usuarios.findByEmailIgnoreCase("cliente@test.cl")).thenReturn(Optional.of(cliente));
        when(productos.findById(5L)).thenReturn(Optional.of(lentes));
    }

    @Test
    void comprarCalculaTotalYDescuentaStock() {
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        BoletaDto dto = service.crear("cliente@test.cl", new BoletaRequest(List.of(new ItemRequest(5L, 2))));

        assertEquals(20000, dto.total());
        assertEquals("Pagado", dto.estado());
        assertEquals(1, lentes.getStock());   // 3 - 2
    }

    @Test
    void comprarMasDelStockLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear("cliente@test.cl", new BoletaRequest(List.of(new ItemRequest(5L, 4)))));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals(3, lentes.getStock());   // no se tocó el stock
    }

    @Test
    void estadoInvalidoLanzaError() {
        assertThrows(ResponseStatusException.class, () -> service.cambiarEstado(1L, "Perdido"));
    }
}
