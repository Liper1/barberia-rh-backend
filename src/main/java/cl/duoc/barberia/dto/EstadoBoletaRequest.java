package cl.duoc.barberia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Cambio de estado de una boleta desde el panel. */
public record EstadoBoletaRequest(
        @NotBlank(message = "El estado es obligatorio.")
        @Pattern(regexp = "Pagada|Atendida|Rechazada", message = "El estado debe ser Pagada, Atendida o Rechazada.")
        String estado) {
}
