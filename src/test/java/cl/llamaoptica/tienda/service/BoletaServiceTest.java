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
        when(productos.findByIdForUpdate(5L)).thenReturn(Optional.of(lentes));
    }

    @Test
    void comprarCalculaTotalYDescuentaStock() {
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        BoletaDto dto = service.crear("cliente@test.cl",
                new BoletaRequest(List.of(new ItemRequest(5L, 2)), "12.345.678-9", "Calle 123", "webpay"));

        assertEquals(20000, dto.total());
        assertEquals("Pagado", dto.estado());
        assertEquals("12.345.678-9", dto.rut());
        assertEquals("Calle 123", dto.direccion());
        assertEquals("webpay", dto.metodoPago());
        assertEquals(1, lentes.getStock());   // 3 - 2
    }

    @Test
    void comprarMasDelStockLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear("cliente@test.cl",
                        new BoletaRequest(List.of(new ItemRequest(5L, 4)), "12.345.678-9", "Calle 123", "webpay")));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals(3, lentes.getStock());   // no se tocó el stock
    }

    @Test
    void estadoInvalidoLanzaError() {
        assertThrows(ResponseStatusException.class, () -> service.cambiarEstado(1L, "Perdido"));
    }

    @Test
    void itemsRepetidosSeSumanYValidanStockEnConjunto() {
        // 2 + 2 = 4 unidades pedidas en total, pero solo hay 3
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear("cliente@test.cl",
                        new BoletaRequest(List.of(new ItemRequest(5L, 2), new ItemRequest(5L, 2)),
                                "12.345.678-9", "Calle 123", "webpay")));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals(3, lentes.getStock());
    }

    @Test
    void itemsRepetidosGeneranUnaSolaLinea() {
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        BoletaDto dto = service.crear("cliente@test.cl",
                new BoletaRequest(List.of(new ItemRequest(5L, 1), new ItemRequest(5L, 2)),
                        "12.345.678-9", "Calle 123", "webpay"));

        assertEquals(1, dto.items().size());
        assertEquals(3, dto.items().get(0).cantidad());
        assertEquals(30000, dto.total());
        assertEquals(0, lentes.getStock());
    }

    @Test
    void noSePuedeRetrocederElEstadoDeUnaOrden() {
        Boleta entregada = new Boleta();
        entregada.setEstado(Boleta.ENTREGADO);
        when(boletas.findById(9L)).thenReturn(Optional.of(entregada));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstado(9L, "Pagado"));
        assertEquals(400, ex.getStatusCode().value());
        assertEquals(Boleta.ENTREGADO, entregada.getEstado());
    }
}
