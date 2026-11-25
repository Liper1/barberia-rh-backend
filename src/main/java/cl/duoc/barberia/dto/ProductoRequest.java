package cl.duoc.barberia.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o reemplazar un producto (servicio).
 * "categoria" es el NOMBRE de la categoria, igual que en el frontend.
 */
public record ProductoRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Size(max = 20, message = "El código puede tener hasta 20 caracteres.")
        String codigo,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 100, message = "El nombre puede tener hasta 100 caracteres.")
        String nombre,

        @NotBlank(message = "La categoría es obligatoria.")
        @Size(max = 50, message = "La categoría puede tener hasta 50 caracteres.")
        String categoria,

        @Size(max = 500, message = "La descripción puede tener hasta 500 caracteres.")
        String descripcion,

        @NotNull(message = "La duración es obligatoria.")
        @Min(value = 1, message = "La duración debe ser de al menos 1 minuto.")
        Integer duracion,

        @NotNull(message = "El precio es obligatorio.")
        @Min(value = 0, message = "El precio debe ser mayor o igual a 0.")
        Integer precio,

        @Min(value = 0, message = "El precio de oferta debe ser mayor o igual a 0.")
        Integer precioOferta,

        @NotNull(message = "El stock es obligatorio.")
        @Min(value = 0, message = "El stock debe ser mayor o igual a 0.")
        Integer stock,

        @NotNull(message = "El stock crítico es obligatorio.")
        @Min(value = 0, message = "El stock crítico debe ser mayor o igual a 0.")
        Integer stockCritico,

        @Size(max = 255, message = "La ruta de la imagen puede tener hasta 255 caracteres.")
        String imagen,

        // Opcional: la version que el panel leyo. Si no coincide con la actual, el PUT responde 409.
        Long version) {
}
