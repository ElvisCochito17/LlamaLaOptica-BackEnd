package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.model.Categoria;
import cl.llamaoptica.tienda.model.Producto;
import cl.llamaoptica.tienda.repository.CategoriaRepository;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository repo;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository repo, ProductoRepository productos) {
        this.repo = repo;
        this.productos = productos;
    }

    public List<Categoria> listar() { return repo.findAll(); }

    public Categoria obtener(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
    }

    public Categoria crear(Categoria c) {
        if (repo.existsByNombreIgnoreCase(c.getNombre())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        c.setId(null);
        return repo.save(c);
    }

    public Categoria actualizar(Long id, Categoria datos) {
        Categoria c = obtener(id);
        // Al renombrar tampoco se permite repetir el nombre de OTRA categoría (el nombre es único)
        if (!c.getNombre().equalsIgnoreCase(datos.getNombre()) && repo.existsByNombreIgnoreCase(datos.getNombre())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        c.setNombre(datos.getNombre());
        c.setDescripcion(datos.getDescripcion());
        return repo.save(c);
    }

    /** Transaccional: si algo falla a mitad de camino no quedan productos a medio desasociar. */
    @Transactional
    public void eliminar(Long id) {
        obtener(id);
        for (Producto producto : productos.findByAnyCategoriaId(id)) {
            producto.getCategorias().removeIf(c -> c.getId().equals(id));
            if (producto.getCategoria() != null && producto.getCategoria().getId().equals(id)) {
                producto.setCategoria(producto.getCategorias().stream().findFirst().orElse(null));
            }
            productos.save(producto);
        }
        repo.deleteById(id);
    }
}
