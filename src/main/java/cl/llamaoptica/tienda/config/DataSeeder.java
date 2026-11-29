package cl.llamaoptica.tienda.config;

import cl.llamaoptica.tienda.model.*;
import cl.llamaoptica.tienda.repository.CategoriaRepository;
import cl.llamaoptica.tienda.repository.ProductoRepository;
import cl.llamaoptica.tienda.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Carga datos iniciales la primera vez que se levanta con la BD vacía. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final PasswordEncoder encoder;

    public DataSeeder(UsuarioRepository usuarios, CategoriaRepository categorias, ProductoRepository productos, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.productos = productos;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() == 0) {
            crearUsuario("Administrador Maestro", "admin@llamalaoptica.cl", "Admin123", Rol.ADMINISTRADOR);
            crearUsuario("Vendedor Demo", "vendedor@llamalaoptica.cl", "Vendedor123", Rol.VENDEDOR);
            crearUsuario("Cliente Demo", "cliente@llamalaoptica.cl", "Cliente123", Rol.CLIENTE);
        }
        if (categorias.count() == 0) {
            Categoria mujer = categorias.save(new Categoria("Lentes de Mujer", "Diseños pensados para ella."));
            Categoria hombre = categorias.save(new Categoria("Lentes de Hombre", "Diseños pensados para él."));
            Categoria sol = categorias.save(new Categoria("Lentes de Sol", "Protección UV para el día a día."));
            categorias.save(new Categoria("Lentes Ópticos", "Monturas para uso diario con receta."));

            if (productos.count() == 0) {
                crearProducto("Lentes de mujer metalicos", "Diseño elegante y liviano, ideal para el uso diario.", 25490, 29990, true, "/img/Lentes1.jpg", mujer);
                crearProducto("Lentes de hombre sencillos", "Estilo clásico y versátil que combina con cualquier outfit.", 20990, 39990, true, "/img/Lentes2.jpg", hombre);
                crearProducto("Lentes de sol clasicos", "Protección UV400 con diseño atemporal.", 18990, 18990, false, "/img/Lentes3.jpg", sol);
            }
        }
    }

    private void crearUsuario(String nombre, String email, String pass, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPassword(encoder.encode(pass));
        u.setRol(rol);
        usuarios.save(u);
    }

    private void crearProducto(String titulo, String desc, int precio, int original, boolean oferta, String img, Categoria cat) {
        Producto p = new Producto();
        p.setTitulo(titulo);
        p.setDescripcionCorta(desc);
        p.setDescripcionLarga(desc);
        p.setPrecio(precio);
        p.setPrecioOriginal(original);
        p.setEnOferta(oferta);
        p.setStock(10);
        p.setImagen(img);
        p.setCategoria(cat);
        productos.save(p);
    }
}
