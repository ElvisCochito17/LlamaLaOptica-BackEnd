package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.*;
import cl.llamaoptica.tienda.model.*;
import cl.llamaoptica.tienda.repository.BoletaRepository;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Lógica de negocio principal: una compra (boleta).
 *  - Valida stock de cada producto.
 *  - Calcula precios y total EN EL SERVIDOR (no se confía en lo que manda el front).
 *  - Descuenta el stock.
 *  Todo en una transacción: si algo falla, no se guarda nada.
 */
@Service
public class BoletaService {

    private static final List<String> ESTADOS = List.of(Boleta.PAGADO, Boleta.ENVIADO, Boleta.ENTREGADO);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final BoletaRepository boletas;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;

    public BoletaService(BoletaRepository boletas, ProductoRepository productos, UsuarioRepository usuarios) {
        this.boletas = boletas;
        this.productos = productos;
        this.usuarios = usuarios;
    }

    @Transactional
    public BoletaDto crear(String emailCliente, BoletaRequest req) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(emailCliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no existe"));

        Boleta b = new Boleta();
        b.setUsuario(usuario);
        b.setFecha(LocalDateTime.now());
        b.setEstado(Boleta.PAGADO);

        int total = 0;
        for (ItemRequest item : req.items()) {
            Producto p = productos.findById(item.productoId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto " + item.productoId() + " no existe"));
            if (p.getStock() < item.cantidad()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para \"" + p.getTitulo() + "\": pediste " + item.cantidad() + " y quedan " + p.getStock());
            }
            p.setStock(p.getStock() - item.cantidad());
            productos.save(p);

            DetalleBoleta d = new DetalleBoleta();
            d.setBoleta(b);
            d.setProducto(p);
            d.setCantidad(item.cantidad());
            d.setPrecioUnitario(p.getPrecio());
            d.setSubtotal(p.getPrecio() * item.cantidad());
            b.getDetalles().add(d);
            total += d.getSubtotal();
        }
        b.setTotal(total);
        return dto(boletas.save(b));
    }

    @Transactional(readOnly = true)
    public List<BoletaDto> listarTodas() {
        return boletas.findAllByOrderByFechaDesc().stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public List<BoletaDto> listarDe(String email) {
        return boletas.findByUsuarioEmailIgnoreCaseOrderByFechaDesc(email).stream().map(this::dto).toList();
    }

    /** Un cliente solo puede ver SUS boletas; admin y vendedor pueden ver cualquiera. */
    @Transactional(readOnly = true)
    public BoletaDto obtener(Long id, String email, boolean esStaff) {
        Boleta b = boletas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada"));
        if (!esStaff && !b.getUsuario().getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta boleta no es tuya");
        }
        return dto(b);
    }

    @Transactional
    public BoletaDto cambiarEstado(Long id, String estado) {
        if (!ESTADOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado inválido. Usa: " + ESTADOS);
        }
        Boleta b = boletas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada"));
        b.setEstado(estado);
        return dto(boletas.save(b));
    }

    private BoletaDto dto(Boleta b) {
        List<ItemDto> items = b.getDetalles().stream()
                .map(d -> new ItemDto(d.getProducto().getId(), d.getProducto().getTitulo(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        Usuario u = b.getUsuario();
        return new BoletaDto(b.getId(), b.getFecha().format(FORMATO), b.getEstado(), b.getTotal(),
                u.getId(), u.getNombre(), u.getEmail(), items);
    }
}
