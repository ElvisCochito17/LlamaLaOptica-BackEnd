package cl.llamaoptica.tienda.controller;

import cl.llamaoptica.tienda.model.Categoria;
import cl.llamaoptica.tienda.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) {
        this.service = service;
    }

    @Operation(summary = "Listar categorías (público)")
    @GetMapping
    public List<Categoria> listar() { return service.listar(); }

    @Operation(summary = "Detalle de una categoría (público)")
    @GetMapping("/{id}")
    public Categoria obtener(@PathVariable Long id) { return service.obtener(id); }

    @Operation(summary = "Crear categoría (ADMINISTRADOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Categoria crear(@Valid @RequestBody Categoria c) { return service.crear(c); }

    @Operation(summary = "Actualizar categoría (ADMINISTRADOR)")
    @PutMapping("/{id}")
    public Categoria actualizar(@PathVariable Long id, @Valid @RequestBody Categoria c) { return service.actualizar(id, c); }

    @Operation(summary = "Eliminar categoría (ADMINISTRADOR)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) { service.eliminar(id); }
}
