package cl.llamaoptica.tienda.controller;

import cl.llamaoptica.tienda.dto.Dtos.ProductoRequest;
import cl.llamaoptica.tienda.dto.Dtos.ProductoDto;
import cl.llamaoptica.tienda.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @Operation(summary = "Listar productos (público). Filtro opcional ?categoriaId=")
    @GetMapping
    public List<ProductoDto> listar(@RequestParam(required = false) Long categoriaId) { return service.listar(categoriaId); }

    @Operation(summary = "Detalle de un producto (público)")
    @GetMapping("/{id}")
    public ProductoDto obtener(@PathVariable Long id) { return service.obtener(id); }

    @Operation(summary = "Crear producto (ADMINISTRADOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoDto crear(@Valid @RequestBody ProductoRequest r) { return service.crear(r); }

    @Operation(summary = "Actualizar producto (ADMINISTRADOR)")
    @PutMapping("/{id}")
    public ProductoDto actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest r) { return service.actualizar(id, r); }

    @Operation(summary = "Eliminar producto (ADMINISTRADOR)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) { service.eliminar(id); }
}
