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
import java.util.Map;
import java.util.TreeMap;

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
        b.setRut(req.rut());
        b.setDireccion(req.direccion());
        b.setMetodoPago(req.metodoPago());

        // Si el mismo producto viene repetido se suman las cantidades, y se procesan ordenados por id:
        // así las filas se bloquean siempre en el mismo orden y dos compras simultáneas no se traban entre sí.
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (ItemRequest item : req.items()) {
            cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);
        }

        int total = 0;
        for (Map.Entry<Long, Integer> linea : cantidades.entrySet()) {
            Long productoId = linea.getKey();
            int cantidad = linea.getValue();
            // Lectura con bloqueo de fila: evita vender dos veces la misma unidad si compran a la vez
            Producto p = productos.findByIdForUpdate(productoId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto " + productoId + " no existe"));
            if (p.getStock() < cantidad) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para \"" + p.getTitulo() + "\": pediste " + cantidad + " y quedan " + p.getStock());
            }
            p.setStock(p.getStock() - cantidad);
            productos.save(p);

            DetalleBoleta d = new DetalleBoleta();
            d.setBoleta(b);
            d.setProducto(p);
            d.setCantidad(cantidad);
            d.setPrecioUnitario(p.getPrecio());
            d.setSubtotal(p.getPrecio() * cantidad);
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
        // El flujo es Pagado -> Enviado -> Entregado: una orden no puede volver a un estado anterior
        if (ESTADOS.indexOf(estado) < ESTADOS.indexOf(b.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se puede retroceder una orden de \"" + b.getEstado() + "\" a \"" + estado + "\"");
        }
        b.setEstado(estado);
        return dto(boletas.save(b));
    }

    private BoletaDto dto(Boleta b) {
        List<ItemDto> items = b.getDetalles().stream()
                .map(d -> new ItemDto(d.getProducto().getId(), d.getProducto().getTitulo(), d.getCantidad(),
                        d.getPrecioUnitario(), d.getSubtotal(), d.getProducto().getImagen()))
                .toList();
        Usuario u = b.getUsuario();
        return new BoletaDto(b.getId(), b.getFecha().format(FORMATO), b.getEstado(), b.getTotal(),
                u.getId(), u.getNombre(), u.getEmail(), b.getRut(), b.getDireccion(), b.getMetodoPago(), items);
    }
}
