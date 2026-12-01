package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.model.Categoria;
import cl.llamaoptica.tienda.model.Producto;
import cl.llamaoptica.tienda.repository.CategoriaRepository;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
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
class CategoriaServiceTest {

    @Mock CategoriaRepository repo;
    @Mock ProductoRepository productos;

    CategoriaService service;
    Categoria mujer;
    Categoria sol;

    @BeforeEach
    void setUp() {
        service = new CategoriaService(repo, productos);
        mujer = new Categoria("Lentes de Mujer", "Para ella");
        mujer.setId(1L);
        sol = new Categoria("Lentes de Sol", "UV");
        sol.setId(2L);
        when(repo.findById(1L)).thenReturn(Optional.of(mujer));
        when(repo.findById(2L)).thenReturn(Optional.of(sol));
        when(repo.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void crearConNombreRepetidoDevuelve409() {
        when(repo.existsByNombreIgnoreCase("Lentes de Sol")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(new Categoria("Lentes de Sol", "otra")));
        assertEquals(409, ex.getStatusCode().value());
        verify(repo, never()).save(any(Categoria.class));
    }

    @Test
    void crearIgnoraElIdQueVengaEnElCuerpo() {
        Categoria nueva = new Categoria("Deportivos", "Para entrenar");
        nueva.setId(77L);

        Categoria guardada = service.crear(nueva);

        assertNull(guardada.getId());
        assertEquals("Deportivos", guardada.getNombre());
    }

    @Test
    void renombrarConElNombreDeOtraCategoriaDevuelve409() {
        when(repo.existsByNombreIgnoreCase("Lentes de Sol")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizar(1L, new Categoria("Lentes de Sol", "x")));
        assertEquals(409, ex.getStatusCode().value());
        assertEquals("Lentes de Mujer", mujer.getNombre());
    }

    @Test
    void cambiarSoloMayusculasDelPropioNombreEsValido() {
        // existsByNombreIgnoreCase devolvería true (es ella misma): el servicio no debe consultarlo
        when(repo.existsByNombreIgnoreCase("LENTES DE MUJER")).thenReturn(true);

        Categoria actualizada = service.actualizar(1L, new Categoria("LENTES DE MUJER", "nueva descripción"));

        assertEquals("LENTES DE MUJER", actualizada.getNombre());
        assertEquals("nueva descripción", actualizada.getDescripcion());
    }

    @Test
    void obtenerCategoriaInexistenteDevuelve404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.obtener(99L));
        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void eliminarCategoriaNoBorraSusProductosSoloLosDesasocia() {
        Producto p = new Producto();
        p.setId(10L);
        p.setCategorias(new ArrayList<>(List.of(mujer, sol)));
        p.setCategoria(mujer);
        when(productos.findByAnyCategoriaId(1L)).thenReturn(List.of(p));

        service.eliminar(1L);

        assertEquals(List.of(sol), p.getCategorias());
        assertSame(sol, p.getCategoria());          // la categoría principal pasa a la que queda
        verify(productos).save(p);
        verify(repo).deleteById(1L);
        verify(productos, never()).deleteById(anyLong());
    }

    @Test
    void eliminarLaUnicaCategoriaDeUnProductoLoDejaSinCategoria() {
        Producto p = new Producto();
        p.setId(11L);
        p.setCategorias(new ArrayList<>(List.of(mujer)));
        p.setCategoria(mujer);
        when(productos.findByAnyCategoriaId(1L)).thenReturn(List.of(p));

        service.eliminar(1L);

        assertTrue(p.getCategorias().isEmpty());
        assertNull(p.getCategoria());
    }

    @Test
    void eliminarCategoriaInexistenteDevuelve404YNoBorraNada() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.eliminar(99L));
        verify(repo, never()).deleteById(anyLong());
    }
}
