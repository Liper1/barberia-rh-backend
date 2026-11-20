package cl.duoc.barberia.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Compra desde el checkout. El usuario sale del token (no del cuerpo) y la
 * tarjeta solo se usa para simular el pago: no se guarda.
 */
public record BoletaRequest(
        @NotNull(message = "Los datos del cliente son obligatorios.")
        @Valid
        DatosClienteDto cliente,

        @NotEmpty(message = "El carrito está vacío.")
        List<@Valid @NotNull(message = "El ítem no puede ser nulo.") ItemBoletaRequest> items,

        @NotBlank(message = "La tarjeta es obligatoria.")
        String tarjeta) {
}
