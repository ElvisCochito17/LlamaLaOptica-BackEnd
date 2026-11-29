package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.dto.Dtos.ProductoRequest;
import cl.llamaoptica.tienda.model.Producto;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repo;
    private final CategoriaService categorias;

    public ProductoService(ProductoRepository repo, CategoriaService categorias) {
        this.repo = repo;
        this.categorias = categorias;
    }

    public List<Producto> listar(Long categoriaId) {
        return categoriaId == null ? repo.findAll() : repo.findByCategoriaId(categoriaId);
    }

    public Producto obtener(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    public Producto crear(ProductoRequest r) {
        return repo.save(aplicar(new Producto(), r));
    }

    public Producto actualizar(Long id, ProductoRequest r) {
        return repo.save(aplicar(obtener(id), r));
    }

    public void eliminar(Long id) {
        obtener(id);
        repo.deleteById(id);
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
        p.setCategoria(r.categoriaId() == null ? null : categorias.obtener(r.categoriaId()));
        return p;
    }
}
