package cl.llamaoptica.tienda.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "producto")
@Getter @Setter @NoArgsConstructor
public class Producto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(length = 500)
    private String descripcionCorta;

    @Column(length = 2000)
    private String descripcionLarga;

    @Column(nullable = false)
    private Integer precio;          // precio vigente en CLP

    private Integer precioOriginal;  // precio sin oferta

    private boolean enOferta;

    @Column(nullable = false)
    private Integer stock;

    private String imagen;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;
}
