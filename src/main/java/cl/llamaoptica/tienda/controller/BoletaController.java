package cl.llamaoptica.tienda.controller;

import cl.llamaoptica.tienda.dto.Dtos.BoletaDto;
import cl.llamaoptica.tienda.dto.Dtos.BoletaRequest;
import cl.llamaoptica.tienda.dto.Dtos.EstadoRequest;
import cl.llamaoptica.tienda.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas / Órdenes")
public class BoletaController {

    private final BoletaService service;

    public BoletaController(BoletaService service) {
        this.service = service;
    }

    @Operation(summary = "Comprar: crea la boleta, valida y descuenta stock (CLIENTE o ADMINISTRADOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BoletaDto crear(@Valid @RequestBody BoletaRequest req, Authentication auth) {
        return service.crear(auth.getName(), req);
    }

    @Operation(summary = "Todas las órdenes (ADMINISTRADOR y VENDEDOR)")
    @GetMapping
    public List<BoletaDto> listar() { return service.listarTodas(); }

    @Operation(summary = "Mis pedidos (usuario autenticado)")
    @GetMapping("/mias")
    public List<BoletaDto> mias(Authentication auth) { return service.listarDe(auth.getName()); }

    @Operation(summary = "Detalle de una orden (staff ve cualquiera; el cliente solo las suyas)")
    @GetMapping("/{id}")
    public BoletaDto obtener(@PathVariable Long id, Authentication auth) {
        boolean staff = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR") || a.getAuthority().equals("ROLE_VENDEDOR"));
        return service.obtener(id, auth.getName(), staff);
    }

    @Operation(summary = "Cambiar estado: Pagado / Enviado / Entregado (ADMINISTRADOR)")
    @PutMapping("/{id}/estado")
    public BoletaDto estado(@PathVariable Long id, @Valid @RequestBody EstadoRequest r) {
        return service.cambiarEstado(id, r.estado());
    }
}
