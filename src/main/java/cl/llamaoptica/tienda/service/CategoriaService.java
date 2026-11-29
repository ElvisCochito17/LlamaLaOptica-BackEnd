package cl.llamaoptica.tienda.service;

import cl.llamaoptica.tienda.model.Categoria;
import cl.llamaoptica.tienda.repository.CategoriaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository repo;

    public CategoriaService(CategoriaRepository repo) {
        this.repo = repo;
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
        c.setNombre(datos.getNombre());
        c.setDescripcion(datos.getDescripcion());
        return repo.save(c);
    }

    public void eliminar(Long id) {
        obtener(id);
        repo.deleteById(id);
    }
}
