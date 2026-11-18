package cl.duoc.barberia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para crear o reemplazar una categoria. */
public record CategoriaRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 50, message = "El nombre puede tener hasta 50 caracteres.")
        String nombre,

        @Size(max = 255, message = "La descripción puede tener hasta 255 caracteres.")
        String descripcion,

        @Size(max = 255, message = "La ruta de la imagen puede tener hasta 255 caracteres.")
        String imagen) {
}
