package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.ProductoRequest;
import cl.llamaoptica.tienda.dto.Dtos.ProductoDto;
import cl.llamaoptica.tienda.model.Categoria;
import cl.llamaoptica.tienda.model.Producto;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repo;
    private final CategoriaService categorias;

    public ProductoService(ProductoRepository repo, CategoriaService categorias) {
        this.repo = repo;
        this.categorias = categorias;
    }

    public List<ProductoDto> listar(Long categoriaId) {
        List<Producto> productos = categoriaId == null ? repo.findAll() : repo.findByAnyCategoriaId(categoriaId);
        return productos.stream().map(this::dto).toList();
    }

    public ProductoDto obtener(Long id) {
        return dto(buscar(id));
    }

    public ProductoDto crear(ProductoRequest r) {
        return dto(repo.save(aplicar(new Producto(), r)));
    }

    public ProductoDto actualizar(Long id, ProductoRequest r) {
        return dto(repo.save(aplicar(buscar(id), r)));
    }

    public void eliminar(Long id) {
        buscar(id);
        repo.deleteById(id);
    }

    private Producto buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    /** Regla de negocio: un producto en oferta debe tener precio original mayor al precio vigente. */
    private Producto aplicar(Producto p, ProductoRequest r) {
        if (r.enOferta() && (r.precioOriginal() == null || r.precioOriginal() <= r.precio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un producto en oferta debe tener un precio original mayor al precio actual");
        }
        p.setTitulo(r.titulo());
        p.setDescripcionCorta(r.descripcionCorta());
        p.setDescripcionLarga(r.descripcionLarga());
        p.setPrecio(r.precio());
        p.setPrecioOriginal(r.precioOriginal() != null ? r.precioOriginal() : r.precio());
        p.setEnOferta(r.enOferta());
        p.setStock(r.stock());
        p.setImagen(r.imagen());
        List<Long> ids = r.categoriaIds() != null && !r.categoriaIds().isEmpty()
                ? r.categoriaIds()
                : r.categoriaId() == null ? List.of() : List.of(r.categoriaId());
        List<Categoria> seleccionadas = new LinkedHashSet<>(ids).stream()
                .map(categorias::obtener)
                .toList();
        p.setCategorias(new ArrayList<>(seleccionadas));
        p.setCategoria(seleccionadas.isEmpty() ? null : seleccionadas.get(0));
        return p;
    }

    private ProductoDto dto(Producto p) {
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        p.getCategorias().forEach(c -> ids.add(c.getId()));
        if (ids.isEmpty() && p.getCategoria() != null) ids.add(p.getCategoria().getId());
        return new ProductoDto(p.getId(), p.getTitulo(), p.getDescripcionCorta(), p.getDescripcionLarga(),
                p.getPrecio(), p.getPrecioOriginal(), p.isEnOferta(), p.getStock(), p.getImagen(), List.copyOf(ids));
    }
}
