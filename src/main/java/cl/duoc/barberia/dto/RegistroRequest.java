package cl.duoc.barberia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Registro publico desde la tienda: siempre crea un usuario de tipo Cliente. */
public record RegistroRequest(
        @NotBlank(message = "El RUN es obligatorio.")
        String run,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 50, message = "El nombre puede tener hasta 50 caracteres.")
        String nombre,

        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 100, message = "Los apellidos pueden tener hasta 100 caracteres.")
        String apellidos,

        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 100, message = "El correo puede tener hasta 100 caracteres.")
        @Pattern(regexp = Patrones.CORREO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Patrones.MENSAJE_CORREO)
        String correo,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
        String clave,

        @Past(message = "La fecha de nacimiento debe ser anterior a hoy.")
        LocalDate fechaNacimiento,

        @NotBlank(message = "La región es obligatoria.")
        @Size(max = 100, message = "La región puede tener hasta 100 caracteres.")
        String region,

        @NotBlank(message = "La comuna es obligatoria.")
        @Size(max = 100, message = "La comuna puede tener hasta 100 caracteres.")
        String comuna,

        @NotBlank(message = "La dirección es obligatoria.")
        @Size(max = 300, message = "La dirección puede tener hasta 300 caracteres.")
        String direccion) {

    /** Normaliza el correo antes de validarlo y guardarlo. */
    public RegistroRequest {
        correo = Patrones.normalizarCorreo(correo);
    }
}
