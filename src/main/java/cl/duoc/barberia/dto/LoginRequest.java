package cl.duoc.barberia.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio.")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria.")
        String clave) {

    /** Normaliza el correo antes de validarlo y guardarlo. */
    public LoginRequest {
        correo = Patrones.normalizarCorreo(correo);
    }
}
