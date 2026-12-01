package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.ProductoDto;
import cl.llamaoptica.tienda.dto.Dtos.ProductoRequest;
import cl.llamaoptica.tienda.model.Categoria;
import cl.llamaoptica.tienda.model.Producto;
import cl.llamaoptica.tienda.repository.ProductoRepository;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductoServiceTest {

    @Mock ProductoRepository repo;
    @Mock CategoriaService categorias;

    ProductoService service;

    @BeforeEach
    void setUp() {
        service = new ProductoService(repo, categorias);
        when(repo.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private ProductoRequest request(int precio, Integer precioOriginal, boolean enOferta, List<Long> categoriaIds) {
        return new ProductoRequest("Lentes test", "corta", "larga", precio, precioOriginal,
                enOferta, 10, "/img/Lentes1.jpg", categoriaIds, null);
    }

    @Test
    void ofertaConPrecioOriginalMenorAlPrecioLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request(20000, 15000, true, null)));
        assertEquals(400, ex.getStatusCode().value());
        verify(repo, never()).save(any(Producto.class));
    }

    @Test
    void ofertaConPrecioOriginalIgualAlPrecioLanzaError() {
        assertThrows(ResponseStatusException.class,
                () -> service.crear(request(20000, 20000, true, null)));
    }

    @Test
    void ofertaSinPrecioOriginalLanzaError() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(request(20000, null, true, null)));
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void ofertaValidaSeGuarda() {
        ProductoDto dto = service.crear(request(22990, 29990, true, null));

        assertTrue(dto.enOferta());
        assertEquals(22990, dto.precio());
        assertEquals(29990, dto.precioOriginal());
        assertEquals(10, dto.stock());
    }

    @Test
    void sinOfertaYSinPrecioOriginalUsaElPrecioActual() {
        ProductoDto dto = service.crear(request(18990, null, false, null));

        assertFalse(dto.enOferta());
        assertEquals(18990, dto.precioOriginal());
    }

    @Test
    void crearAsignaLasCategoriasIndicadas() {
        Categoria sol = new Categoria("Lentes de Sol", "UV");
        sol.setId(3L);
        when(categorias.obtener(3L)).thenReturn(sol);

        ProductoDto dto = service.crear(request(18990, null, false, List.of(3L)));

        assertEquals(List.of(3L), dto.categoriaIds());
    }

    @Test
    void obtenerProductoInexistenteDevuelve404() {
        when(repo.findById(anyLong())).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.obtener(999L));
        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void eliminarProductoInexistenteDevuelve404YNoBorraNada() {
        when(repo.findById(anyLong())).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.eliminar(999L));
        assertEquals(404, ex.getStatusCode().value());
        verify(repo, never()).deleteById(anyLong());
    }
}
