package cl.llamaoptica.tienda.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** Todos los DTOs (objetos de entrada/salida de la API) en un solo archivo. */
public final class Dtos {
    private Dtos() {}

    // ---------- Auth ----------
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record RegisterRequest(@NotBlank String nombre,
                                  @NotBlank @Email String email,
                                  @NotBlank @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password,
                                  @Min(0) @Max(120) Integer edad) {}

    public record AuthResponse(String token, Long id, String nombre, String email, String rol, Integer edad) {}

    public record PerfilRequest(@NotBlank String nombre,
                                @NotBlank @Email String email,
                                @Min(0) @Max(120) Integer edad) {}

    // ---------- Usuario ----------
    public record UsuarioDto(Long id, String nombre, String email, Integer edad, String rol) {}

    /** En la actualización la contraseña es opcional (si viene vacía no se cambia). */
    public record UsuarioRequest(@NotBlank String nombre,
                                 @NotBlank @Email String email,
                                 String password,
                                 @Min(0) @Max(120) Integer edad,
                                 @NotBlank String rol) {}

    // ---------- Producto ----------
    public record ProductoRequest(@NotBlank String titulo,
                                  String descripcionCorta,
                                  String descripcionLarga,
                                  @NotNull @Min(0) Integer precio,
                                  @Min(0) Integer precioOriginal,
                                  boolean enOferta,
                                  @NotNull @Min(0) Integer stock,
                                  String imagen,
                                  List<@NotNull Long> categoriaIds,
                                  Long categoriaId) {}

    public record ProductoDto(Long id, String titulo, String descripcionCorta,
                              String descripcionLarga, Integer precio, Integer precioOriginal,
                              boolean enOferta, Integer stock, String imagen, List<Long> categoriaIds) {}

    // ---------- Boleta ----------
    public record ItemRequest(@NotNull Long productoId, @NotNull @Min(1) Integer cantidad) {}

    public record BoletaRequest(@NotEmpty @Valid List<ItemRequest> items,
                                @NotBlank @Size(max = 30) String rut,
                                @NotBlank @Size(max = 300) String direccion,
                                @NotBlank @Pattern(regexp = "webpay|mercadopago|transferencia") String metodoPago) {}

    public record EstadoRequest(@NotBlank String estado) {}

    public record ItemDto(Long productoId, String titulo, Integer cantidad,
                          Integer precioUnitario, Integer subtotal, String imagen) {}

    public record BoletaDto(Long id, String fecha, String estado, Integer total,
                            Long usuarioId, String usuarioNombre, String usuarioEmail,
                            String rut, String direccion, String metodoPago, List<ItemDto> items) {}
}
