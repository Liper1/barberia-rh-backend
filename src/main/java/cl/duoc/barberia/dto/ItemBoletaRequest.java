package cl.duoc.barberia.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Una linea del carrito. Solo se envia el producto y la cantidad:
 * el nombre y el precio los pone el servidor (no se confia en el precio del navegador).
 */
public record ItemBoletaRequest(
        @NotNull(message = "El productoId es obligatorio.")
        Long productoId,

        @NotNull(message = "La cantidad es obligatoria.")
        @Min(value = 1, message = "La cantidad debe ser mayor a 0.")
        Integer cantidad) {
}
