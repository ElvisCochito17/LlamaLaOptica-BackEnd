package cl.llamaoptica.tienda.repository;

import cl.llamaoptica.tienda.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    @Query("select distinct p from Producto p left join p.categorias c " +
            "where c.id = :categoriaId or p.categoria.id = :categoriaId")
    List<Producto> findByAnyCategoriaId(@Param("categoriaId") Long categoriaId);

    /**
     * Lee el producto bloqueando la fila (SELECT ... FOR UPDATE) hasta que termine la transacción.
     * Se usa al comprar: así dos compras simultáneas no pueden leer el mismo stock y venderlo dos veces.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);
}
