package cl.llamaoptica.tienda.controller;

import cl.llamaoptica.tienda.dto.Dtos.UsuarioDto;
import cl.llamaoptica.tienda.dto.Dtos.UsuarioRequest;
import cl.llamaoptica.tienda.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios (solo ADMINISTRADOR)")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @Operation(summary = "Listar usuarios")
    @GetMapping
    public List<UsuarioDto> listar() { return service.listar(); }

    @Operation(summary = "Detalle de un usuario")
    @GetMapping("/{id}")
    public UsuarioDto obtener(@PathVariable Long id) { return service.obtener(id); }

    @Operation(summary = "Crear usuario con cualquier rol")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crear(@Valid @RequestBody UsuarioRequest r) { return service.crear(r); }

    @Operation(summary = "Actualizar usuario")
    @PutMapping("/{id}")
    public UsuarioDto actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest r, Authentication auth) { return service.actualizar(id, r, auth.getName()); }

    @Operation(summary = "Eliminar usuario")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Authentication auth) { service.eliminar(id, auth.getName()); }
}
